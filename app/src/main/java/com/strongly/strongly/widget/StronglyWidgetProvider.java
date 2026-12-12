package com.strongly.strongly.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.strongly.strongly.R;
import com.strongly.strongly.ui.FavoritesActivity;
import com.strongly.strongly.ui.MyRoutinesActivity;
import com.strongly.strongly.ui.SplashActivity;
import com.strongly.strongly.ui.WidgetConfigActivity;
import com.strongly.strongly.util.Prefs;
import com.strongly.strongly.util.ReminderScheduler;
import com.strongly.strongly.util.RoutineManager;
import com.strongly.strongly.util.StreakManager;

/** Play-compliant Home Screen AppWidget supporting 3 customizable UI styles. */
public class StronglyWidgetProvider extends AppWidgetProvider {

    private static final int[] WEEK_DAY_IDS = {
            R.id.wd_0, R.id.wd_1, R.id.wd_2, R.id.wd_3, R.id.wd_4, R.id.wd_5, R.id.wd_6
    };

    private static final String KEY_PENDING_STYLE = "widget_style_pending";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        Prefs.init(context);
        for (int appWidgetId : appWidgetIds) {
            updateOne(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        Prefs.init(context);
        for (int id : appWidgetIds) {
            Prefs.remove(WidgetConfigActivity.KEY_STYLE + "_" + id);
        }
    }

    public static void refreshAll(Context context) {
        if (context == null) return;
        Context appCtx = context.getApplicationContext();
        AppWidgetManager mgr = AppWidgetManager.getInstance(appCtx);
        if (mgr == null) return;
        int[] ids = mgr.getAppWidgetIds(new ComponentName(appCtx, StronglyWidgetProvider.class));
        if (ids != null) {
            for (int id : ids) updateOne(appCtx, mgr, id);
        }
        int[] compactIds = mgr.getAppWidgetIds(new ComponentName(appCtx, StronglyCompactWidgetProvider.class));
        if (compactIds != null) {
            for (int id : compactIds) StronglyCompactWidgetProvider.updateOne(appCtx, mgr, id);
        }
        int[] slimIds = mgr.getAppWidgetIds(new ComponentName(appCtx, StronglySlimWidgetProvider.class));
        if (slimIds != null) {
            for (int id : slimIds) StronglySlimWidgetProvider.updateOne(appCtx, mgr, id);
        }
        int[] microIds = mgr.getAppWidgetIds(new ComponentName(appCtx, StronglyMicroWidgetProvider.class));
        if (microIds != null) {
            for (int id : microIds) StronglyMicroWidgetProvider.updateOne(appCtx, mgr, id);
        }
        int[] squareIds = mgr.getAppWidgetIds(new ComponentName(appCtx, StronglySquareWidgetProvider.class));
        if (squareIds != null) {
            for (int id : squareIds) StronglySquareWidgetProvider.updateOne(appCtx, mgr, id);
        }
    }

    public static String resolveStyle(int appWidgetId, String pendingKey, String defaultStyle) {
        String perKey = WidgetConfigActivity.KEY_STYLE + "_" + appWidgetId;
        String perStyle = Prefs.getString(perKey, "");
        if (perStyle != null && !perStyle.isEmpty()) return perStyle;

        String pending = Prefs.getString(pendingKey, "");
        if (pending != null && !pending.isEmpty()) {
            Prefs.putString(perKey, pending);
            Prefs.remove(pendingKey);
            return pending;
        }
        Prefs.putString(perKey, defaultStyle);
        return defaultStyle;
    }

    public static void clearDeleted(Context context, int[] appWidgetIds) {
        Prefs.init(context);
        for (int id : appWidgetIds) {
            Prefs.remove(WidgetConfigActivity.KEY_STYLE + "_" + id);
        }
    }

    private static void updateOne(Context context, AppWidgetManager mgr, int appWidgetId) {
        String fallback = Prefs.getString(WidgetConfigActivity.KEY_STYLE, WidgetConfigActivity.STYLE_STREAK);
        String style = resolveStyle(appWidgetId, KEY_PENDING_STYLE, fallback);
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        int routines = RoutineManager.getAll().size();
        String remText = ReminderScheduler.isEnabled() ? ReminderScheduler.formattedTime() : "Off";

        PendingIntent launchPi = activityPi(context, 10, SplashActivity.class);

        RemoteViews views;
        if (WidgetConfigActivity.STYLE_HUB.equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_hub);
            views.setTextViewText(R.id.widget_streak, streak > 0
                    ? "🔥 " + streak + (streak == 1 ? " Day Streak" : " Days Streak")
                    : "🔥 Start Streak");
            views.setTextViewText(R.id.widget_meta, "Routines: " + routines + " • Reminder: " + remText);
            views.setOnClickPendingIntent(R.id.widget_root, launchPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
            views.setOnClickPendingIntent(R.id.widget_routines_btn, activityPi(context, 11, MyRoutinesActivity.class));
            views.setOnClickPendingIntent(R.id.widget_favs_btn, activityPi(context, 12, FavoritesActivity.class));
        } else if (WidgetConfigActivity.STYLE_FOCUS.equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_focus);
            views.setTextViewText(R.id.widget_streak, "🔥 " + streak);
            views.setTextViewText(R.id.widget_status, doneToday ? "DONE TODAY ✓" : "TODAY'S FOCUS");
            views.setTextViewText(R.id.widget_meta, "⏰ Reminder: " + remText + "\n⚡ " + routines + (routines == 1 ? " Routine" : " Routines"));
            views.setOnClickPendingIntent(R.id.widget_root, launchPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
        } else if (WidgetConfigActivity.STYLE_MINIMAL.equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_minimal);
            views.setTextViewText(R.id.widget_streak, streak + (streak == 1 ? " DAY" : " DAYS"));
            views.setTextViewText(R.id.widget_status, doneToday ? "LOCKED IN 🔒" : "READY TO SWEAT");
            views.setTextColor(R.id.widget_status, doneToday ? 0xFFA3D223 : 0xB3FFFFFF);
            views.setTextViewText(R.id.widget_meta, "⏰ " + remText);
            views.setOnClickPendingIntent(R.id.widget_root, launchPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
        } else {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly);
            views.setTextViewText(R.id.widget_status, doneToday ? "✓ Done Today" : "Ready to Train");
            views.setTextColor(R.id.widget_status, doneToday ? 0xFFA3D223 : 0xB3FFFFFF);
            views.setTextViewText(R.id.widget_streak, streak > 0
                    ? "🔥 " + streak + (streak == 1 ? " Day Streak" : " Days Streak")
                    : "🔥 Start Your Streak");
            views.setTextViewText(R.id.widget_meta, "Routines: " + routines + " • Reminder: " + remText);

            boolean[] week = StreakManager.currentWeekStatuses();
            for (int i = 0; i < 7; i++) {
                boolean done = i < week.length && week[i];
                views.setInt(WEEK_DAY_IDS[i], "setBackgroundResource",
                        done ? R.drawable.bg_widget_day_done : R.drawable.bg_widget_day_todo);
                views.setTextColor(WEEK_DAY_IDS[i], done ? 0xFF141416 : 0x99FFFFFF);
            }
            views.setOnClickPendingIntent(R.id.widget_root, launchPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
        }

        mgr.updateAppWidget(appWidgetId, views);
    }

    public static PendingIntent activityPi(Context context, int reqCode, Class<?> cls) {
        Intent i = new Intent(context, cls);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(
                context,
                reqCode,
                i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
