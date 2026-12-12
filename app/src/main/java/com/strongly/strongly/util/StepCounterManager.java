package com.strongly.strongly.util;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

import com.google.gson.JsonObject;
import com.strongly.strongly.net.ApiClient;
import com.strongly.strongly.net.ApiConstants;

import java.time.LocalDate;

/** Tracks daily steps via Android's hardware TYPE_STEP_COUNTER sensor and syncs to backend. */
public final class StepCounterManager {
    private static final String KEY_DATE = "steps_date";
    private static final String KEY_BASELINE = "steps_baseline";
    private static final String KEY_TODAY = "steps_today";
    private static final String KEY_GOAL = "steps_goal";

    public interface StepListener {
        void onStepsUpdated(int todaySteps);
    }

    private static SensorEventListener activeListener;
    private static long lastSyncAtMs = 0;
    private static int lastSyncedSteps = -1;

    private StepCounterManager() {}

    public static boolean hasPermission(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true;
        return ContextCompat.checkSelfPermission(c, Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean hasHardwareSensor(Context c) {
        SensorManager sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        return sm != null && sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null;
    }

    private static void ensureToday() {
        String today = LocalDate.now().toString();
        String savedDate = Prefs.getString(KEY_DATE, "");
        if (!today.equals(savedDate)) {
            Prefs.putString(KEY_DATE, today);
            Prefs.putString(KEY_BASELINE, "-1");
            Prefs.putString(KEY_TODAY, "0");
            lastSyncedSteps = -1;
        }
    }

    public static int getTodaySteps() {
        ensureToday();
        try {
            return Math.max(0, Integer.parseInt(Prefs.getString(KEY_TODAY, "0")));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static int getGoal() {
        try {
            int g = Integer.parseInt(Prefs.getString(KEY_GOAL, "6000"));
            return g > 0 ? g : 6000;
        } catch (NumberFormatException e) {
            return 6000;
        }
    }

    public static void setGoal(int goal) {
        Prefs.putString(KEY_GOAL, String.valueOf(Math.max(1000, goal)));
    }

    public static int addManualSteps(int delta) {
        ensureToday();
        int updated = Math.max(0, getTodaySteps() + delta);
        Prefs.putString(KEY_TODAY, String.valueOf(updated));
        syncToServer(updated, true);
        return updated;
    }

    public static void mergeServerSteps(int serverSteps) {
        ensureToday();
        int local = getTodaySteps();
        if (serverSteps > local) {
            Prefs.putString(KEY_TODAY, String.valueOf(serverSteps));
        }
    }

    public static void startListening(Context c, StepListener listener) {
        if (c == null || !hasPermission(c)) return;
        SensorManager sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        if (sm == null) return;
        Sensor sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (sensor == null) return;

        stopListening(c);
        activeListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                if (event == null || event.values == null || event.values.length == 0) return;
                ensureToday();
                long raw = (long) event.values[0];
                long baseline;
                try {
                    baseline = Long.parseLong(Prefs.getString(KEY_BASELINE, "-1"));
                } catch (NumberFormatException e) {
                    baseline = -1;
                }
                if (baseline < 0 || raw < baseline) {
                    baseline = raw;
                    Prefs.putString(KEY_BASELINE, String.valueOf(baseline));
                }
                int sensorSteps = (int) Math.max(0, raw - baseline);
                int current = Math.max(getTodaySteps(), sensorSteps);
                Prefs.putString(KEY_TODAY, String.valueOf(current));
                if (listener != null) listener.onStepsUpdated(current);
                syncToServer(current, false);
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {}
        };
        sm.registerListener(activeListener, sensor, SensorManager.SENSOR_DELAY_UI);
    }

    public static void stopListening(Context c) {
        if (c == null || activeListener == null) return;
        SensorManager sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        if (sm != null) {
            sm.unregisterListener(activeListener);
        }
        activeListener = null;
    }

    public static void syncToServer(int steps, boolean force) {
        if (!Session.isAuthenticated() || steps <= 0) return;
        long now = System.currentTimeMillis();
        if (!force && (steps - lastSyncedSteps < 25) && (now - lastSyncAtMs < 20_000)) return;
        lastSyncAtMs = now;
        lastSyncedSteps = steps;

        JsonObject body = new JsonObject();
        body.addProperty("steps", steps);
        body.addProperty("date", LocalDate.now().toString());
        ApiClient.get().post(ApiConstants.SYNC_STEPS, body, r -> { });
    }
}
