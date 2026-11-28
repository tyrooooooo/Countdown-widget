package com.countdownwidget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.ChronoUnit;

/**
 * Material 3 popup dialog Activity shown when placing a new widget or tapping an existing one.
 * Uses an inline 3-column spinner DatePicker with a live countdown preview pill.
 */
public class CountdownConfigActivity extends Activity {

    private static final String STATE_DATE = "state_selected_date";

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private LocalDate selectedDate;

    private EditText titleInput;
    private DatePicker datePicker;
    private TextView previewChip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Default to CANCELED so backing out while placing a new widget cancels placement cleanly.
        setResult(RESULT_CANCELED);

        Intent intent = getIntent();
        if (intent != null) {
            appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
            );
        }
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        if (getWindow() != null) {
            getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        setContentView(R.layout.activity_countdown_config);

        if (getWindow() != null) {
            getWindow().setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT
            );
        }

        titleInput = findViewById(R.id.input_title);
        datePicker = findViewById(R.id.date_picker);
        previewChip = findViewById(R.id.date_preview_chip);
        Button cancelButton = findViewById(R.id.button_cancel);
        Button saveButton = findViewById(R.id.button_save);

        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_DATE)) {
            selectedDate = LocalDate.parse(savedInstanceState.getString(STATE_DATE));
        } else {
            LocalDate existingDate = WidgetPrefs.getTargetDate(this, appWidgetId);
            selectedDate = (existingDate != null) ? existingDate : LocalDate.now().plusDays(1);

            String existingTitle = WidgetPrefs.getTitle(this, appWidgetId);
            if (existingTitle != null) {
                titleInput.setText(existingTitle);
                titleInput.setSelection(existingTitle.length());
            }
        }

        datePicker.init(
                selectedDate.getYear(),
                selectedDate.getMonthValue() - 1,
                selectedDate.getDayOfMonth(),
                (view, year, monthOfYear, dayOfMonth) -> {
                    selectedDate = LocalDate.of(year, monthOfYear + 1, dayOfMonth);
                    updatePreviewChip();
                }
        );

        updatePreviewChip();

        cancelButton.setOnClickListener(v -> finish());
        saveButton.setOnClickListener(v -> saveAndFinish());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        LocalDate current = readPickerDate();
        outState.putString(STATE_DATE, current.toString());
    }

    private LocalDate readPickerDate() {
        if (datePicker == null) {
            return selectedDate != null ? selectedDate : LocalDate.now().plusDays(1);
        }
        datePicker.clearFocus();
        return LocalDate.of(
                datePicker.getYear(),
                datePicker.getMonth() + 1,
                datePicker.getDayOfMonth()
        );
    }

    private void updatePreviewChip() {
        long diff = ChronoUnit.DAYS.between(LocalDate.now(), selectedDate);
        String summary;
        if (diff > 0) {
            int qty = (int) Math.min(diff, Integer.MAX_VALUE);
            summary = diff + " " + getResources().getQuantityString(R.plurals.days_left, qty);
        } else if (diff == 0) {
            summary = getString(R.string.today_label);
        } else {
            long past = Math.abs(diff);
            int qty = (int) Math.min(past, Integer.MAX_VALUE);
            summary = past + " " + getResources().getQuantityString(R.plurals.days_ago, qty);
        }
        String dateText = selectedDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM));
        previewChip.setText(getString(R.string.preview_chip_format, summary, dateText));
    }

    private void saveAndFinish() {
        selectedDate = readPickerDate();
        String rawTitle = titleInput.getText().toString().trim();
        String finalTitle = rawTitle.isEmpty() ? getString(R.string.default_title) : rawTitle;

        WidgetPrefs.save(this, appWidgetId, finalTitle, selectedDate);

        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(this);
        CountdownWidgetProvider.updateWidget(this, appWidgetManager, appWidgetId);
        CountdownWidgetProvider.scheduleMidnightRefresh(this);

        Intent result = new Intent();
        result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_OK, result);
        finish();
    }
}
