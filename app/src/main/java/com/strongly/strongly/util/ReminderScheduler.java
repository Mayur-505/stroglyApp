package com.strongly.strongly.util;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.google.gson.JsonObject;
import com.strongly.strongly.net.ApiClient;
import com.strongly.strongly.net.ApiConstants;

import java.util.Calendar;
import java.util.Locale;

/** Persists and schedules the daily workout reminder via AlarmManager. */
public final class ReminderScheduler {
    public static final String CHANNEL_ID = "workout_reminders_v2";
    private static final String KEY_ENABLED = "reminder_enabled";
    private static final String KEY_HOUR = "reminder_hour";
    private static final String KEY_MINUTE = "reminder_minute";
    private static final int REQUEST_CODE = 4201;

    private ReminderScheduler() {}

    public static boolean isEnabled() {
        return Prefs.getBool(KEY_ENABLED, false);
    }

    public static int getHour() {
        try {
            return Integer.parseInt(Prefs.getString(KEY_HOUR, "7"));
        } catch (NumberFormatException e) {
            return 7;
        }
    }

    public static int getMinute() {
        try {
            return Integer.parseInt(Prefs.getString(KEY_MINUTE, "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static String formattedTime() {
        int h = getHour();
        int m = getMinute();
        String amPm = h >= 12 ? "PM" : "AM";
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        return String.format(Locale.US, "%02d:%02d %s", h12, m, amPm);
    }

    public static void saveAndApply(Context c, boolean enabled, int hour, int minute) {
        Prefs.putBool(KEY_ENABLED, enabled);
        Prefs.putString(KEY_HOUR, String.valueOf(hour));
        Prefs.putString(KEY_MINUTE, String.valueOf(minute));
        if (enabled) {
            scheduleNext(c, hour, minute, false);
        } else {
            cancel(c);
        }
        com.strongly.strongly.widget.StronglyWidgetProvider.refreshAll(c);
        syncToServer(enabled, hour, minute);
    }

    public static void syncToServer(boolean enabled, int hour, int minute) {
        if (!Session.isAuthenticated()) return;
        JsonObject body = new JsonObject();
        body.addProperty("enabled", enabled);
        body.addProperty("hour", hour);
        body.addProperty("minute", minute);
        ApiClient.get().put(ApiConstants.WORKOUT_REMINDER, body, r -> { });
    }

    public static void syncFromServer(Context c, Runnable onUpdated) {
        if (!Session.isAuthenticated()) return;
        Context appCtx = c.getApplicationContext();
        ApiClient.get().get(ApiConstants.WORKOUT_REMINDER, null, r -> {
            if (!r.isOk() || r.data == null || !r.data.isJsonObject()) return;
            JsonObject o = r.data.getAsJsonObject();
            if (o.has("data") && o.get("data").isJsonObject()) o = o.getAsJsonObject("data");
            boolean enabled = o.has("enabled") && !o.get("enabled").isJsonNull() && o.get("enabled").getAsBoolean();
            int hour = o.has("hour") && !o.get("hour").isJsonNull() ? o.get("hour").getAsInt() : 7;
            int minute = o.has("minute") && !o.get("minute").isJsonNull() ? o.get("minute").getAsInt() : 0;
            Prefs.putBool(KEY_ENABLED, enabled);
            Prefs.putString(KEY_HOUR, String.valueOf(hour));
            Prefs.putString(KEY_MINUTE, String.valueOf(minute));
            if (enabled) {
                scheduleNext(appCtx, hour, minute, false);
            } else {
                cancel(appCtx);
            }
            if (onUpdated != null) onUpdated.run();
        });
    }

    public static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "Daily Workout Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            ch.setDescription("Daily reminder to keep your workout streak going.");
            nm.createNotificationChannel(ch);
        }
    }

    public static void scheduleNext(Context c, int hour, int minute, boolean forceTomorrow) {
        ensureChannel(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        if (forceTomorrow || cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        PendingIntent pi = pendingIntent(c);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        }
    }

    public static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.cancel(pendingIntent(c));
        }
    }

    private static PendingIntent pendingIntent(Context c) {
        Intent i = new Intent(c, WorkoutReminderReceiver.class);
        return PendingIntent.getBroadcast(
                c,
                REQUEST_CODE,
                i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
