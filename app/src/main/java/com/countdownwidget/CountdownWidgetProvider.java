package com.countdownwidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.ChronoUnit;

/**
 * Home screen AppWidgetProvider displaying a Material You countdown card.
 * Tapping any widget opens CountdownConfigActivity for that specific widget ID.
 */
public class CountdownWidgetProvider extends AppWidgetProvider {

    static final String ACTION_MIDNIGHT_REFRESH = "com.countdownwidget.ACTION_MIDNIGHT_REFRESH";
    private static final int MIDNIGHT_ALARM_REQUEST_CODE = 10001;

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
        }
        scheduleMidnightRefresh(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        if (ACTION_MIDNIGHT_REFRESH.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            refreshAllWidgets(context);
            scheduleMidnightRefresh(context);
        }
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            WidgetPrefs.delete(context, appWidgetId);
        }
    }

    @Override
    public void onDisabled(Context context) {
        cancelMidnightRefresh(context);
    }

    static void refreshAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName component = new ComponentName(context, CountdownWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(component);
        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    static void updateWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_countdown);

        LocalDate targetDate = WidgetPrefs.getTargetDate(context, appWidgetId);
        String title = WidgetPrefs.getTitle(context, appWidgetId);

        if (targetDate == null) {
            views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_unconfigured_title));
            views.setTextViewText(R.id.widget_days, "—");
            views.setTextViewText(R.id.widget_unit, context.getString(R.string.widget_unconfigured_subtitle));
            views.setViewVisibility(R.id.widget_date, View.GONE);
        } else {
            String displayTitle = (title == null || title.trim().isEmpty())
                    ? context.getString(R.string.default_title)
                    : title.trim();

            long daysDiff = ChronoUnit.DAYS.between(LocalDate.now(), targetDate);
            String daysText;
            String unitText;

            if (daysDiff > 0) {
                daysText = String.valueOf(daysDiff);
                unitText = context.getResources().getQuantityString(
                        R.plurals.days_left, (int) Math.min(daysDiff, Integer.MAX_VALUE));
            } else if (daysDiff == 0) {
                daysText = "0";
                unitText = context.getString(R.string.today_label);
            } else {
                long pastDays = Math.abs(daysDiff);
                daysText = "+" + pastDays;
                unitText = context.getResources().getQuantityString(
                        R.plurals.days_ago, (int) Math.min(pastDays, Integer.MAX_VALUE));
            }

            String formattedDate = targetDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM));

            views.setTextViewText(R.id.widget_title, displayTitle);
            views.setTextViewText(R.id.widget_days, daysText);
            views.setTextViewText(R.id.widget_unit, unitText);
            views.setViewVisibility(R.id.widget_date, View.VISIBLE);
            views.setTextViewText(R.id.widget_date, formattedDate);
        }

        // Tapping the widget opens the popup configuration dialog for this specific widget ID.
        Intent configIntent = new Intent(context, CountdownConfigActivity.class);
        configIntent.setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE);
        configIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        // Unique URI ensures PendingIntents for different widget IDs never collide.
        configIntent.setData(Uri.parse("countdown://widget/" + appWidgetId));
        configIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent);

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    static void scheduleMidnightRefresh(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, CountdownWidgetProvider.class));
        if (ids == null || ids.length == 0) {
            cancelMidnightRefresh(context);
            return;
        }

        long nextMidnightMillis = LocalDate.now()
                .plusDays(1)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();

        // Inexact alarm requires zero special permissions on Android 12+ and preserves battery.
        alarmManager.set(AlarmManager.RTC, nextMidnightMillis, getMidnightPendingIntent(context));
    }

    private static void cancelMidnightRefresh(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            alarmManager.cancel(getMidnightPendingIntent(context));
        }
    }

    private static PendingIntent getMidnightPendingIntent(Context context) {
        Intent intent = new Intent(context, CountdownWidgetProvider.class);
        intent.setAction(ACTION_MIDNIGHT_REFRESH);
        return PendingIntent.getBroadcast(
                context,
                MIDNIGHT_ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
