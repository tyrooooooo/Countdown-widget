# Keep AppWidgetProvider and configuration Activity entry points
-keep class com.countdownwidget.CountdownWidgetProvider { *; }
-keep class com.countdownwidget.CountdownConfigActivity { *; }

# Strip debug/verbose logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
