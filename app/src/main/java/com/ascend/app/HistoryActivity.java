
package com.ascend.app;

import android.os.Bundle;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;

    private TextView totalDaysText;
    private TextView totalCompletedText;
    private TextView emptyHistoryText;

    private LinearLayout historyContainer;

    private final int darkGreen = Color.parseColor("#263D32");
    private final int green = Color.parseColor("#496D56");
    private final int lightGreen = Color.parseColor("#E2E9DF");

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                });

        databaseHelper = new DatabaseHelper(this);

        totalDaysText = findViewById(R.id.totalDaysText);
        totalCompletedText = findViewById(R.id.totalCompletedText);
        emptyHistoryText = findViewById(R.id.emptyHistoryText);
        historyContainer = findViewById(R.id.historyContainer);

        findViewById(R.id.backButton).setOnClickListener(
                view -> finish()
        );

        loadHistory();
    }

    private void loadHistory() {

        historyContainer.removeAllViews();

        int totalDays = 0;
        int totalCompleted = 0;

        try (Cursor cursor = databaseHelper.getHistory()) {

            while (cursor.moveToNext()) {

                String date = cursor.getString(0);
                int total = cursor.getInt(1);
                int completed = cursor.getInt(2);

                totalDays++;
                totalCompleted += completed;

                addHistoryCard(date, total, completed);
            }
        }

        totalDaysText.setText(String.valueOf(totalDays));

        totalCompletedText.setText(
                String.valueOf(totalCompleted)
        );

        emptyHistoryText.setVisibility(
                totalDays == 0 ? View.VISIBLE : View.GONE
        );
    }

    private void addHistoryCard(
            String date, int total, int completed) {

        int percentage = total == 0 ? 0 :
                Math.round(completed * 100f / total);

        if (completed < total) {
            percentage = Math.min(99, percentage);
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(12));

        card.setBackground(background);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = dp(12);

        card.setLayoutParams(cardParams);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView dateText = new TextView(this);
        dateText.setText(formatDate(date));
        dateText.setTextSize(16);
        dateText.setTextColor(darkGreen);
        dateText.setTypeface(null, Typeface.BOLD);

        header.addView(dateText,
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                ));

        TextView percentageText = new TextView(this);
        percentageText.setText(percentage + "%");
        percentageText.setTextSize(16);
        percentageText.setTextColor(green);
        percentageText.setTypeface(null, Typeface.BOLD);

        header.addView(percentageText);

        card.addView(header);

        ProgressBar progressBar = new ProgressBar(
                this, null,
                android.R.attr.progressBarStyleHorizontal
        );

        progressBar.setMax(100);
        progressBar.setProgress(percentage);

        progressBar.setProgressTintList(
                ColorStateList.valueOf(green)
        );

        progressBar.setProgressBackgroundTintList(
                ColorStateList.valueOf(lightGreen)
        );

        LinearLayout.LayoutParams progressParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(8)
                );

        progressParams.topMargin = dp(12);
        progressParams.bottomMargin = dp(12);

        card.addView(progressBar, progressParams);

        TextView details = new TextView(this);

        details.setText(
                completed + " of " + total + " tasks completed"
        );

        details.setTextColor(green);
        details.setTextSize(13);

        card.addView(details);

        TextView viewTasks = new TextView(this);

        viewTasks.setText("View tasks ›");
        viewTasks.setTextColor(green);
        viewTasks.setTextSize(13);
        viewTasks.setTypeface(null, Typeface.BOLD);
        viewTasks.setPadding(0, dp(12), 0, 0);

        card.addView(viewTasks);

        card.setOnClickListener(
                view -> showDayDetails(date)
        );

        historyContainer.addView(card);
    }

    private void showDayDetails(String date) {

        StringBuilder details = new StringBuilder();

        try (Cursor cursor =
                     databaseHelper.getTasksByDate(date)) {

            while (cursor.moveToNext()) {

                String name = cursor.getString(0);
                String duration = cursor.getString(1);
                boolean completed = cursor.getInt(2) == 1;
                String scheduledTime = cursor.getString(3);
                String completedAt = cursor.getString(4);

                details.append(completed ? "✓ " : "○ ");
                details.append(name).append("\n");

                if (duration != null && !duration.isEmpty()) {

                    details.append("Duration: ")
                            .append(duration)
                            .append("\n");
                }

                if (scheduledTime != null &&
                        !scheduledTime.isEmpty()) {

                    details.append("Scheduled: ")
                            .append(formatTime(scheduledTime))
                            .append("\n");
                }

                if (completed && completedAt != null &&
                        !completedAt.isEmpty()) {

                    details.append("Completed at: ")
                            .append(formatTime(completedAt))
                            .append("\n");
                }

                details.append(
                        completed ? "Completed" : "Not completed"
                );

                details.append("\n\n");
            }
        }

        new AlertDialog.Builder(this)
                .setTitle(formatDate(date))
                .setMessage(details.toString().trim())
                .setPositiveButton("Close", null)
                .show();
    }

    private String formatDate(String date) {

        try {

            SimpleDateFormat input =
                    new SimpleDateFormat(
                            "yyyy-MM-dd", Locale.US);

            SimpleDateFormat output =
                    new SimpleDateFormat(
                            "dd MMMM yyyy", Locale.getDefault());

            Date parsedDate = input.parse(date);

            return parsedDate == null ?
                    date : output.format(parsedDate);

        } catch (Exception e) {

            return date;
        }
    }

    private String formatTime(String time) {

        try {

            SimpleDateFormat input =
                    new SimpleDateFormat(
                            "HH:mm:ss", Locale.US);

            SimpleDateFormat output =
                    new SimpleDateFormat(
                            "h:mm a", Locale.getDefault());

            Date parsedTime = input.parse(time);

            return parsedTime == null ?
                    time : output.format(parsedTime);

        } catch (Exception e) {

            return time;
        }
    }

    private int dp(int value) {

        return Math.round(
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    @Override
    protected void onDestroy() {

        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }
}
