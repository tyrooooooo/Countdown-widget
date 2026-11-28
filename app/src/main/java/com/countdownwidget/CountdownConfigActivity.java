package com.countdownwidget;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;

/**
 * Lightweight popup dialog Activity shown when placing a new widget or tapping an existing one.
 * Lets users enter a title and pick a target date independently per widget instance.
 */
public class CountdownConfigActivity extends Activity {

    private static final String STATE_DATE = "state_selected_date";

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private LocalDate selectedDate;

    private EditText titleInput;
    private TextView dateValueView;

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
        dateValueView = findViewById(R.id.input_date);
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

        updateDateLabel();

        dateValueView.setOnClickListener(v -> showDatePicker());
        cancelButton.setOnClickListener(v -> finish());
        saveButton.setOnClickListener(v -> saveAndFinish());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedDate != null) {
            outState.putString(STATE_DATE, selectedDate.toString());
        }
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate = LocalDate.of(year, month + 1, dayOfMonth);
                    updateDateLabel();
                },
                selectedDate.getYear(),
                selectedDate.getMonthValue() - 1,
                selectedDate.getDayOfMonth()
        );
        dialog.show();
    }

    private void updateDateLabel() {
        String formatted = selectedDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG));
        dateValueView.setText(formatted);
    }

    private void saveAndFinish() {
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
