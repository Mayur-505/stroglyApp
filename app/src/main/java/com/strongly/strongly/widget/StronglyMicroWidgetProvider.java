package com.strongly.strongly.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

import com.strongly.strongly.R;
import com.strongly.strongly.ui.SplashActivity;
import com.strongly.strongly.util.Prefs;
import com.strongly.strongly.util.StreakManager;

/** 1x1 Micro widget supporting 3 distinct styles: micro_neon, micro_circle, micro_play. */
public class StronglyMicroWidgetProvider extends AppWidgetProvider {
    public static final String PENDING_KEY = "widget_pending_micro";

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
        String style = StronglyWidgetProvider.resolveStyle(appWidgetId, PENDING_KEY, "micro_neon");
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        PendingIntent launchPi = StronglyWidgetProvider.activityPi(context, 40, SplashActivity.class);

        RemoteViews views;
        if ("micro_circle".equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_micro_lime);
            views.setTextViewText(R.id.widget_streak, "🔥" + streak);
            views.setTextViewText(R.id.widget_status, streak == 1 ? "DAY" : "DAYS");
        } else if ("micro_play".equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_micro_play);
            views.setTextViewText(R.id.widget_status, doneToday ? "DONE ✓" : "TRAIN");
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
        } else {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_micro);
            views.setTextViewText(R.id.widget_streak, "🔥" + streak);
            views.setTextViewText(R.id.widget_status, doneToday ? "DONE ✓" : "GO ▶");
        }
        views.setOnClickPendingIntent(R.id.widget_root, launchPi);
        mgr.updateAppWidget(appWidgetId, views);
    }
}
