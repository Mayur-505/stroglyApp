package com.strongly.strongly.ui;

import android.Manifest;
import android.app.AlarmManager;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.strongly.strongly.util.ReminderScheduler;

import java.util.Locale;

/** Shared bottom sheet for configuring the daily workout reminder (used by Home and Profile). */
public final class ReminderSheet {
    private static final int LIME = Kit.LIME;

    public interface PermissionRequester {
        void requestNotificationPermission(int hour, int minute);
    }

    private ReminderSheet() {}

    public static void show(Context c, boolean initialEnabled, PermissionRequester permRequester, Runnable onSaved) {
        final boolean[] enabled = {initialEnabled};
        final int[] hour = {ReminderScheduler.getHour()};
        final int[] minute = {ReminderScheduler.getMinute()};

        LinearLayout sheet = new LinearLayout(c);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF161619);
        float r = Kit.dp(c, 26);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(bg);
        sheet.setPadding(Kit.dp(c, 20), Kit.dp(c, 22), Kit.dp(c, 20), Kit.dp(c, 34));

        sheet.addView(Kit.text(c, "Daily Workout Reminder", 19, 800, 0xFFFFFFFF));
        sheet.addView(Kit.text(c, "Get a daily nudge to keep your streak alive.", 13, 400, 0x8AFFFFFF),
                Kit.lp(c, -2, -2, 0, 4, 0, 18));

        LinearLayout toggleRow = new LinearLayout(c);
        toggleRow.setGravity(Gravity.CENTER_VERTICAL);
        toggleRow.setBackground(Kit.rounded(c, 0xFF1F1F24, 14, 1, 0x14FFFFFF));
        toggleRow.setPadding(Kit.dp(c, 16), Kit.dp(c, 12), Kit.dp(c, 12), Kit.dp(c, 12));
        toggleRow.addView(Kit.text(c, "Enable Daily Reminder", 15, 600, 0xFFFFFFFF),
                new LinearLayout.LayoutParams(0, -2, 1f));
        SwitchCompat sw = new SwitchCompat(c);
        sw.setChecked(enabled[0]);
        sw.setOnCheckedChangeListener((btn, isChecked) -> enabled[0] = isChecked);
        toggleRow.addView(sw);
        sheet.addView(toggleRow, Kit.lp(c, -1, -2, 0, 0, 0, 12));

        LinearLayout timeRow = new LinearLayout(c);
        timeRow.setGravity(Gravity.CENTER_VERTICAL);
        timeRow.setBackground(Kit.rounded(c, 0xFF1F1F24, 14, 1, 0x14FFFFFF));
        timeRow.setPadding(Kit.dp(c, 16), Kit.dp(c, 14), Kit.dp(c, 16), Kit.dp(c, 14));
        timeRow.addView(Kit.text(c, "Reminder Time", 15, 600, 0xFFFFFFFF),
                new LinearLayout.LayoutParams(0, -2, 1f));
        TextView timeVal = Kit.text(c, formatTime(hour[0], minute[0]), 15, 800, LIME);
        timeRow.addView(timeVal);
        timeRow.setOnClickListener(v -> new TimePickerDialog(c, (tp, h, m) -> {
            hour[0] = h;
            minute[0] = m;
            timeVal.setText(formatTime(h, m));
        }, hour[0], minute[0], false).show());
        sheet.addView(timeRow, Kit.lp(c, -1, -2, 0, 0, 0, 20));

        BottomSheetDialog dialog = new BottomSheetDialog(c);
        dialog.setContentView(sheet);
        View s = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (s != null) s.setBackgroundColor(0x00000000);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);

        LinearLayout saveBtn = new LinearLayout(c);
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setBackground(Kit.rounded(c, LIME, 25));
        saveBtn.addView(Kit.text(c, "Save Reminder", 15, 800, 0xFF141416));
        saveBtn.setOnClickListener(v -> {
            dialog.dismiss();
            if (enabled[0] && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                permRequester.requestNotificationPermission(hour[0], minute[0]);
                return;
            }
            ReminderScheduler.saveAndApply(c, enabled[0], hour[0], minute[0]);
            if (enabled[0] && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
                if (am != null && !am.canScheduleExactAlarms()) {
                    Toast.makeText(c, "Please allow 'Alarms & reminders' for exact-time notifications.", Toast.LENGTH_LONG).show();
                    try {
                        c.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + c.getPackageName())));
                    } catch (Exception ignored) { }
                } else {
                    Toast.makeText(c, "Daily reminder set for " + ReminderScheduler.formattedTime(), Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(c, enabled[0]
                        ? "Daily reminder set for " + ReminderScheduler.formattedTime()
                        : "Daily reminder turned off", Toast.LENGTH_SHORT).show();
            }
            if (onSaved != null) onSaved.run();
        });
        sheet.addView(saveBtn, new LinearLayout.LayoutParams(-1, Kit.dp(c, 50)));

        TextView testBtn = Kit.text(c, "Send Test Notification", 13, 700, LIME);
        testBtn.setGravity(Gravity.CENTER);
        testBtn.setPadding(0, Kit.dp(c, 14), 0, Kit.dp(c, 4));
        testBtn.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                permRequester.requestNotificationPermission(hour[0], minute[0]);
                return;
            }
            com.strongly.strongly.util.WorkoutReminderReceiver.showNotification(c);
        });
        sheet.addView(testBtn, new LinearLayout.LayoutParams(-1, -2));
        dialog.show();
    }

    public static void handlePermissionResult(Context c, boolean granted, int hour, int minute, Runnable onDone) {
        if (granted) {
            ReminderScheduler.saveAndApply(c, true, hour, minute);
            Toast.makeText(c, "Daily reminder set for " + ReminderScheduler.formattedTime(), Toast.LENGTH_SHORT).show();
        } else {
            ReminderScheduler.saveAndApply(c, false, hour, minute);
            Toast.makeText(c, "Notification permission is required for reminders.", Toast.LENGTH_SHORT).show();
        }
        if (onDone != null) onDone.run();
    }

    private static String formatTime(int h, int m) {
        String amPm = h >= 12 ? "PM" : "AM";
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        return String.format(Locale.US, "%02d:%02d %s", h12, m, amPm);
    }
}
