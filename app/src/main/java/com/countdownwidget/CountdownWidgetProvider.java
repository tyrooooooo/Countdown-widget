package com.countdownwidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Responsive Material You AppWidgetProvider that adapts cleanly across every
 * launcher grid shape: 1x1, 2x1, 3x1/4x1, 1x2, 2x2, and 3x2/4x2+.
 */
public class CountdownWidgetProvider extends AppWidgetProvider {

    static final String ACTION_MIDNIGHT_REFRESH = "com.countdownwidget.ACTION_MIDNIGHT_REFRESH";
    private static final int MIDNIGHT_ALARM_REQUEST_CODE = 10001;

    // Responsive width/height breakpoints in dp
    private static final float WIDTH_MEDIUM_DP = 110f;
    private static final float WIDTH_WIDE_DP = 205f;
    private static final float HEIGHT_TALL_DP = 110f;

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
        }
        scheduleMidnightRefresh(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(
            Context context,
            AppWidgetManager appWidgetManager,
            int appWidgetId,
            Bundle newOptions
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions);
        updateWidget(context, appWidgetManager, appWidgetId);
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
        DisplayData data = buildDisplayData(context, appWidgetId);
        PendingIntent clickIntent = createConfigPendingIntent(context, appWidgetId);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+: Provide all 6 responsive layouts so the launcher switches
            // smoothly in real time as the user drags the resize handles.
            Map<SizeF, RemoteViews> sizeMapping = new LinkedHashMap<>();
            sizeMapping.put(
                    new SizeF(40f, 40f),
                    bindLayout(context, R.layout.widget_countdown_tiny, data, clickIntent, true, false)
            );
            sizeMapping.put(
                    new SizeF(WIDTH_MEDIUM_DP, 40f),
                    bindLayout(context, R.layout.widget_countdown_compact_wide, data, clickIntent, true, true)
            );
            sizeMapping.put(
                    new SizeF(WIDTH_WIDE_DP, 40f),
                    bindLayout(context, R.layout.widget_countdown_wide, data, clickIntent, false, true)
            );
            sizeMapping.put(
                    new SizeF(40f, HEIGHT_TALL_DP),
                    bindLayout(context, R.layout.widget_countdown_tall, data, clickIntent, true, true)
            );
            sizeMapping.put(
                    new SizeF(WIDTH_MEDIUM_DP, HEIGHT_TALL_DP),
                    bindLayout(context, R.layout.widget_countdown_square, data, clickIntent, false, true)
            );
            sizeMapping.put(
                    new SizeF(WIDTH_WIDE_DP, HEIGHT_TALL_DP),
                    bindLayout(context, R.layout.widget_countdown_large, data, clickIntent, false, true)
            );
            appWidgetManager.updateAppWidget(appWidgetId, new RemoteViews(sizeMapping));
        } else {
            // Android 8.0-11 fallback using reported widget bounds
            Bundle options = appWidgetManager.getAppWidgetOptions(appWidgetId);
            int minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 130);
            int minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 130);
            RemoteViews views = buildLegacyResponsiveViews(context, minW, minH, data, clickIntent);
            appWidgetManager.updateAppWidget(appWidgetId, views);
        }
    }

    private static RemoteViews buildLegacyResponsiveViews(
            Context context,
            int widthDp,
            int heightDp,
            DisplayData data,
            PendingIntent clickIntent
    ) {
        if (heightDp < HEIGHT_TALL_DP) {
            if (widthDp < WIDTH_MEDIUM_DP) {
                return bindLayout(context, R.layout.widget_countdown_tiny, data, clickIntent, true, false);
            } else if (widthDp < WIDTH_WIDE_DP) {
                return bindLayout(context, R.layout.widget_countdown_compact_wide, data, clickIntent, true, true);
            } else {
                return bindLayout(context, R.layout.widget_countdown_wide, data, clickIntent, false, true);
            }
        } else {
            if (widthDp < WIDTH_MEDIUM_DP) {
                return bindLayout(context, R.layout.widget_countdown_tall, data, clickIntent, true, true);
            } else if (widthDp < WIDTH_WIDE_DP) {
                return bindLayout(context, R.layout.widget_countdown_square, data, clickIntent, false, true);
            } else {
                return bindLayout(context, R.layout.widget_countdown_large, data, clickIntent, false, true);
            }
        }
    }

    private static RemoteViews bindLayout(
            Context context,
            int layoutResId,
            DisplayData data,
            PendingIntent clickIntent,
            boolean useShortUnit,
            boolean hasDateView
    ) {
        RemoteViews views = new RemoteViews(context.getPackageName(), layoutResId);
        views.setTextViewText(R.id.widget_title, data.title);
        views.setTextViewText(R.id.widget_days, data.daysText);
        views.setTextViewText(R.id.widget_unit, useShortUnit ? data.shortUnitText : data.unitText);

        if (hasDateView) {
            if (data.formattedDate.isEmpty()) {
                views.setViewVisibility(R.id.widget_date, View.GONE);
            } else {
                views.setViewVisibility(R.id.widget_date, View.VISIBLE);
                views.setTextViewText(R.id.widget_date, data.formattedDate);
            }
        }

        views.setOnClickPendingIntent(R.id.widget_root, clickIntent);
        return views;
    }

    private static PendingIntent createConfigPendingIntent(Context context, int appWidgetId) {
        Intent configIntent = new Intent(context, CountdownConfigActivity.class);
        configIntent.setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE);
        configIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        // Unique URI ensures PendingIntents for independent widgets never collide.
        configIntent.setData(Uri.parse("countdown://widget/" + appWidgetId));
        configIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        return PendingIntent.getActivity(
                context,
                appWidgetId,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static DisplayData buildDisplayData(Context context, int appWidgetId) {
        LocalDate targetDate = WidgetPrefs.getTargetDate(context, appWidgetId);
        String title = WidgetPrefs.getTitle(context, appWidgetId);

        if (targetDate == null) {
            return new DisplayData(
                    context.getString(R.string.widget_unconfigured_title),
                    "—",
                    context.getString(R.string.widget_unconfigured_subtitle),
                    context.getString(R.string.widget_unconfigured_short),
                    ""
            );
        }

        String displayTitle = (title == null || title.trim().isEmpty())
                ? context.getString(R.string.default_title)
                : title.trim();

        long daysDiff = ChronoUnit.DAYS.between(LocalDate.now(), targetDate);
        String daysText;
        String unitText;
        String shortUnitText;

        if (daysDiff > 0) {
            int qty = (int) Math.min(daysDiff, Integer.MAX_VALUE);
            daysText = String.valueOf(daysDiff);
            unitText = context.getResources().getQuantityString(R.plurals.days_left, qty);
            shortUnitText = context.getResources().getQuantityString(R.plurals.days_short, qty);
        } else if (daysDiff == 0) {
            daysText = "0";
            unitText = context.getString(R.string.today_label);
            shortUnitText = context.getString(R.string.today_short);
        } else {
            long pastDays = Math.abs(daysDiff);
            int qty = (int) Math.min(pastDays, Integer.MAX_VALUE);
            daysText = "+" + pastDays;
            unitText = context.getResources().getQuantityString(R.plurals.days_ago, qty);
            shortUnitText = context.getResources().getQuantityString(R.plurals.days_ago_short, qty);
        }

        String formattedDate = targetDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM));
        return new DisplayData(displayTitle, daysText, unitText, shortUnitText, formattedDate);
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

    private static final class DisplayData {
        final String title;
        final String daysText;
        final String unitText;
        final String shortUnitText;
        final String formattedDate;

        DisplayData(String title, String daysText, String unitText, String shortUnitText, String formattedDate) {
            this.title = title;
            this.daysText = daysText;
            this.unitText = unitText;
            this.shortUnitText = shortUnitText;
            this.formattedDate = formattedDate;
        }
    }
}
