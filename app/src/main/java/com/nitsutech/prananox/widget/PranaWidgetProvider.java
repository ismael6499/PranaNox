package com.nitsutech.prananox.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.ui.MainActivity;

/**
 * Discreet OLED Home Screen widget:
 * Shows flame icon + discipline days, wave icon + breath streak,
 * and a 1-tap button to launch the 2-minute Quick Redirect flow.
 */
public class PranaWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_REFRESH = "com.nitsutech.prananox.ACTION_WIDGET_REFRESH";

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            updateOne(context, mgr, id);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_REFRESH.equals(intent.getAction())) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, PranaWidgetProvider.class));
            onUpdate(context, mgr, ids);
        }
    }

    public static void refreshAll(Context context) {
        Intent i = new Intent(context, PranaWidgetProvider.class);
        i.setAction(ACTION_REFRESH);
        context.sendBroadcast(i);
    }

    private static void updateOne(Context context, AppWidgetManager mgr, int widgetId) {
        PranaRepository repo = PranaRepository.getInstance(context);
        int retentionDays = repo.getCurrentRetentionDays();
        int breathStreak = repo.getBreathingStreakDays();

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_prananox);
        views.setTextViewText(R.id.widget_ret_days, context.getString(R.string.widget_days_fmt, retentionDays));
        views.setTextViewText(R.id.widget_breath_days, context.getString(R.string.widget_breath_fmt, breathStreak));

        Intent openApp = new Intent(context, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent piOpen = PendingIntent.getActivity(
                context, 10, openApp, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, piOpen);

        Intent redirectIntent = new Intent(context, MainActivity.class);
        redirectIntent.setAction(MainActivity.ACTION_QUICK_REDIRECT);
        redirectIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent piRedirect = PendingIntent.getActivity(
                context, 11, redirectIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_btn_redirect, piRedirect);

        mgr.updateAppWidget(widgetId, views);
    }
}
