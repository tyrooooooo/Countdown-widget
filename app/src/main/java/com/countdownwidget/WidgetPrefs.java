package com.countdownwidget;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Per-widget SharedPreferences storage keyed by appWidgetId.
 * Supports unlimited independent countdown widgets with individual M3 shapes.
 */
final class WidgetPrefs {

    static final String SHAPE_ROUNDED = "rounded";
    static final String SHAPE_PILL = "pill";
    static final String SHAPE_LEAF = "leaf";
    static final String SHAPE_CLOVER = "clover";
    static final String SHAPE_SCALLOP = "scallop";

    private static final String PREFS_NAME = "countdown_widget_prefs";
    private static final String KEY_TITLE_PREFIX = "title_";
    private static final String KEY_DATE_PREFIX = "date_";
    private static final String KEY_SHAPE_PREFIX = "shape_";

    private WidgetPrefs() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    static void save(Context context, int appWidgetId, String title, LocalDate targetDate, String shape) {
        String safeShape = isValidShape(shape) ? shape : SHAPE_ROUNDED;
        prefs(context).edit()
                .putString(KEY_TITLE_PREFIX + appWidgetId, title)
                .putString(KEY_DATE_PREFIX + appWidgetId, targetDate.toString())
                .putString(KEY_SHAPE_PREFIX + appWidgetId, safeShape)
                .apply();
    }

    static String getTitle(Context context, int appWidgetId) {
        return prefs(context).getString(KEY_TITLE_PREFIX + appWidgetId, null);
    }

    static LocalDate getTargetDate(Context context, int appWidgetId) {
        String iso = prefs(context).getString(KEY_DATE_PREFIX + appWidgetId, null);
        if (iso == null) {
            return null;
        }
        try {
            return LocalDate.parse(iso);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    static String getShape(Context context, int appWidgetId) {
        String shape = prefs(context).getString(KEY_SHAPE_PREFIX + appWidgetId, SHAPE_ROUNDED);
        return isValidShape(shape) ? shape : SHAPE_ROUNDED;
    }

    static boolean hasConfig(Context context, int appWidgetId) {
        return getTargetDate(context, appWidgetId) != null;
    }

    static void delete(Context context, int appWidgetId) {
        prefs(context).edit()
                .remove(KEY_TITLE_PREFIX + appWidgetId)
                .remove(KEY_DATE_PREFIX + appWidgetId)
                .remove(KEY_SHAPE_PREFIX + appWidgetId)
                .apply();
    }

    private static boolean isValidShape(String shape) {
        return SHAPE_ROUNDED.equals(shape)
                || SHAPE_PILL.equals(shape)
                || SHAPE_LEAF.equals(shape)
                || SHAPE_CLOVER.equals(shape)
                || SHAPE_SCALLOP.equals(shape);
    }
}
