package com.strongly.strongly.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

import com.strongly.strongly.R;
import com.strongly.strongly.ui.SplashActivity;
import com.strongly.strongly.util.Prefs;
import com.strongly.strongly.util.RoutineManager;
import com.strongly.strongly.util.StreakManager;

/** 2x2 Square widget supporting 3 styles: square_bento, square_neon, square_week. */
public class StronglySquareWidgetProvider extends AppWidgetProvider {
    public static final String PENDING_KEY = "widget_pending_square";
    private static final int[] WEEK_IDS = {
            R.id.wd_0, R.id.wd_1, R.id.wd_2, R.id.wd_3, R.id.wd_4, R.id.wd_5, R.id.wd_6
    };

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        Prefs.init(context);
        for (int appWidgetId : appWidgetIds) {
            updateOne(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        StronglyWidgetProvider.clearDeleted(context, appWidgetIds);
    }

    static void updateOne(Context context, AppWidgetManager mgr, int appWidgetId) {
        String style = StronglyWidgetProvider.resolveStyle(appWidgetId, PENDING_KEY, "square_bento");
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        int routines = RoutineManager.getAll().size();
        PendingIntent launchPi = StronglyWidgetProvider.activityPi(context, 50, SplashActivity.class);

        RemoteViews views;
        if ("square_neon".equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_square_neon);
            views.setTextViewText(R.id.widget_streak, String.valueOf(streak));
            views.setTextViewText(R.id.widget_status, doneToday ? "LOCKED IN 🔒" : "READY TO SWEAT");
            views.setTextColor(R.id.widget_status, doneToday ? 0xFFA3D223 : 0xB3FFFFFF);
        } else if ("square_week".equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_square_week);
            views.setTextViewText(R.id.widget_streak, "🔥 " + streak + (streak == 1 ? " Day" : " Days"));
            views.setTextViewText(R.id.widget_status, doneToday ? "✓ Done Today" : "This Week");
            boolean[] week = StreakManager.currentWeekStatuses();
            for (int i = 0; i < 7; i++) {
                boolean done = i < week.length && week[i];
                views.setInt(WEEK_IDS[i], "setBackgroundResource",
                        done ? R.drawable.bg_widget_day_done : R.drawable.bg_widget_day_todo);
                views.setTextColor(WEEK_IDS[i], done ? 0xFF141416 : 0x99FFFFFF);
            }
        } else {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_square);
            views.setTextViewText(R.id.widget_streak, "🔥 " + streak + (streak == 1 ? " Day" : " Days"));
            views.setTextViewText(R.id.widget_status, doneToday ? "✓ Done Today" : "Ready to Train");
            views.setTextColor(R.id.widget_status, doneToday ? 0xFFA3D223 : 0xB3FFFFFF);
            views.setTextViewText(R.id.widget_meta, routines + (routines == 1 ? " Custom Routine" : " Custom Routines"));
        }
        views.setOnClickPendingIntent(R.id.widget_root, launchPi);
        views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
        mgr.updateAppWidget(appWidgetId, views);
    }
}
