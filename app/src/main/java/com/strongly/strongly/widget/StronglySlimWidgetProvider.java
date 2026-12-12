package com.strongly.strongly.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

import com.strongly.strongly.R;
import com.strongly.strongly.ui.FavoritesActivity;
import com.strongly.strongly.ui.MyRoutinesActivity;
import com.strongly.strongly.ui.SplashActivity;
import com.strongly.strongly.util.Prefs;
import com.strongly.strongly.util.ReminderScheduler;
import com.strongly.strongly.util.StreakManager;

/** 4x1 Slim Bar widget supporting 3 styles: slim_bar, slim_pills, slim_reminder. */
public class StronglySlimWidgetProvider extends AppWidgetProvider {
    public static final String PENDING_KEY = "widget_pending_slim";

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
        String style = StronglyWidgetProvider.resolveStyle(appWidgetId, PENDING_KEY, "slim_bar");
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        String remText = ReminderScheduler.isEnabled() ? ReminderScheduler.formattedTime() : "Off";
        PendingIntent launchPi = StronglyWidgetProvider.activityPi(context, 30, SplashActivity.class);

        RemoteViews views;
        if ("slim_pills".equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_slim_pills);
            views.setOnClickPendingIntent(R.id.widget_root, launchPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
            views.setOnClickPendingIntent(R.id.widget_routines_btn,
                    StronglyWidgetProvider.activityPi(context, 31, MyRoutinesActivity.class));
            views.setOnClickPendingIntent(R.id.widget_favs_btn,
                    StronglyWidgetProvider.activityPi(context, 32, FavoritesActivity.class));
        } else if ("slim_reminder".equals(style)) {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_slim_reminder);
            views.setTextViewText(R.id.widget_meta, "⏰ Reminder: " + remText);
            views.setTextViewText(R.id.widget_streak, "🔥 " + streak + (streak == 1 ? " Day Streak" : " Days Streak"));
            views.setOnClickPendingIntent(R.id.widget_root, launchPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
        } else {
            views = new RemoteViews(context.getPackageName(), R.layout.widget_strongly_slim);
            String label = streak > 0
                    ? "🔥 " + streak + (streak == 1 ? " Day Streak" : " Days Streak") + (doneToday ? " • Done ✓" : " • Ready")
                    : "🔥 Start Your Streak Today";
            views.setTextViewText(R.id.widget_streak, label);
            views.setOnClickPendingIntent(R.id.widget_root, launchPi);
            views.setOnClickPendingIntent(R.id.widget_start_btn, launchPi);
        }
        mgr.updateAppWidget(appWidgetId, views);
    }
}
