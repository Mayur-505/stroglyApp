package com.strongly.strongly.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

import com.strongly.strongly.R;
import com.strongly.strongly.ui.MyRoutinesActivity;
import com.strongly.strongly.ui.SplashActivity;
import com.strongly.strongly.util.Prefs;
import com.strongly.strongly.util.RoutineManager;
import com.strongly.strongly.util.StreakManager;

/** 2x1 Mini widget supporting 3 styles: compact_streak, compact_action, compact_routine. */
public class StronglyCompactWidgetProvider extends AppWidgetProvider {
    public static final String PENDING_KEY = "widget_pending_compact";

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
        String style = StronglyWidgetProvider.resolveStyle(appWidgetId, PENDING_KEY, "compact_streak");
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        int routines = RoutineManager.getAll().size();
        PendingIntent launchPi = StronglyWidgetProvider.activityPi(context, 20, SplashActivity.class);

        RemoteViews views;
        if ("compact_action".equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_compact_action);
            views.setTextViewText(R.id.widget_brand, "STRONGLY");
            views.setTextViewText(R.id.widget_streak, doneToday ? "Done Today ✓" : "Train Now");
            views.setOnClickPendingIntent(R.id.widget_root, launchPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
        } else if ("compact_routine".equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_compact_action);
            views.setTextViewText(R.id.widget_brand, "MY ROUTINES");
            views.setTextViewText(R.id.widget_streak, "⚡ " + routines + (routines == 1 ? " Routine" : " Routines"));
            PendingIntent rtPi = StronglyWidgetProvider.activityPi(context, 21, MyRoutinesActivity.class);
            views.setOnClickPendingIntent(R.id.widget_root, rtPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, rtPi);
        } else {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_compact);
            views.setTextViewText(R.id.widget_streak, "🔥 " + streak);
            views.setTextViewText(R.id.widget_status, doneToday ? "Done Today ✓" : (streak == 1 ? "Day Streak" : "Days Streak"));
            views.setTextColor(R.id.widget_status, doneToday ? 0xFFA3D223 : 0xB3FFFFFF);
            views.setOnClickPendingIntent(R.id.widget_root, launchPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
        }
        mgr.updateAppWidget(appWidgetId, views);
    }
}
