package com.strongly.strongly.util;

import android.Manifest;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.strongly.strongly.R;
import com.strongly.strongly.ui.SplashActivity;

/** Shows the daily workout reminder notification and schedules the next day's alarm. */
public class WorkoutReminderReceiver extends BroadcastReceiver {
    private static final int NOTIFICATION_ID = 4201;

    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs.init(context);
        if (!ReminderScheduler.isEnabled()) return;

        if (Intent.ACTION_BOOT_COMPLETED.equals(intent != null ? intent.getAction() : null)) {
            ReminderScheduler.scheduleNext(context, ReminderScheduler.getHour(), ReminderScheduler.getMinute(), false);
            return;
        }

        // Schedule tomorrow's reminder first
        ReminderScheduler.scheduleNext(context, ReminderScheduler.getHour(), ReminderScheduler.getMinute(), true);
        showNotification(context);
    }

    public static void showNotification(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        ReminderScheduler.ensureChannel(context);
        int streak = StreakManager.currentStreak();
        String title = streak > 0 ? "Keep your " + streak + "-day streak alive!" : "Time to Train!";
        String body = StreakManager.isCompletedToday()
                ? "Great job today! Ready for an extra stretch or recovery?"
                : "Your daily Strongly workout is waiting. Let's get moving!";

        Intent openIntent = new Intent(context, SplashActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(contentIntent);

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIFICATION_ID, builder.build());
        }
    }
}
