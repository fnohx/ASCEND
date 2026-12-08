package com.ascend.app;

import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class FocusAnalyticsActivity extends AppCompatActivity {

    private FocusDatabaseHelper databaseHelper;

    private TextView weeklyMinutesText;
    private TextView weeklySessionsText;
    private TextView dailyAverageText;
    private TextView bestDayText;

    private LinearLayout weeklyChartContainer;
    private LinearLayout sessionHistoryContainer;

    private final int GREEN = Color.parseColor("#496D56");
    private final int DARK_GREEN = Color.parseColor("#263D32");
    private final int MUTED = Color.parseColor("#87978B");
    private final int LIGHT = Color.parseColor("#E7E9E0");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(
                getWindow(), false
        );

        setContentView(R.layout.activity_focus_analytics);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom
                    );

                    return insets;
                }
        );

        databaseHelper = new FocusDatabaseHelper(this);

        weeklyMinutesText = findViewById(R.id.weeklyMinutesText);
        weeklySessionsText = findViewById(R.id.weeklySessionsText);
        dailyAverageText = findViewById(R.id.dailyAverageText);
        bestDayText = findViewById(R.id.bestDayText);

        weeklyChartContainer =
                findViewById(R.id.weeklyChartContainer);

        sessionHistoryContainer =
                findViewById(R.id.sessionHistoryContainer);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null) {
            loadAnalytics();
        }
    }

    private void loadAnalytics() {

        int weeklyMinutes =
                databaseHelper.getWeeklyFocusMinutes();

        int weeklySessions =
                databaseHelper.getWeeklySessionCount();

        weeklyMinutesText.setText(weeklyMinutes + " min");

        weeklySessionsText.setText(
                String.valueOf(weeklySessions)
        );

        Calendar today = Calendar.getInstance();

        int elapsedDays =
                (today.get(Calendar.DAY_OF_WEEK)
                        - Calendar.MONDAY + 7) % 7 + 1;

        int average = Math.round(
                (float) weeklyMinutes / elapsedDays
        );

        dailyAverageText.setText(average + " min");

        loadWeeklyChart();
        loadSessionHistory();
    }

    private void loadWeeklyChart() {

        weeklyChartContainer.removeAllViews();

        String[] days = {
                "Mon", "Tue", "Wed", "Thu",
                "Fri", "Sat", "Sun"
        };

        int[] minutes = new int[7];

        Calendar calendar = Calendar.getInstance();

        int difference =
                (calendar.get(Calendar.DAY_OF_WEEK)
                        - Calendar.MONDAY + 7) % 7;

        calendar.add(
                Calendar.DAY_OF_MONTH,
                -difference
        );

        SimpleDateFormat dateFormat =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                );

        int maximum = 0;
        int bestDay = -1;

        for (int i = 0; i < 7; i++) {

            String date =
                    dateFormat.format(calendar.getTime());

            minutes[i] =
                    databaseHelper.getFocusMinutesForDate(date);

            if (minutes[i] > maximum) {
                maximum = minutes[i];
                bestDay = i;
            }

            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        if (bestDay == -1) {
            bestDayText.setText("--");
        } else {
            bestDayText.setText(days[bestDay]);
        }

        int scale = Math.max(maximum, 1);

        for (int i = 0; i < 7; i++) {

            LinearLayout column = new LinearLayout(this);

            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
            );

            LinearLayout.LayoutParams columnParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1f
                    );

            columnParams.setMargins(dp(2), 0, dp(2), 0);

            column.setLayoutParams(columnParams);

            TextView value = new TextView(this);

            value.setText(String.valueOf(minutes[i]));
            value.setTextSize(10);
            value.setTextColor(DARK_GREEN);
            value.setGravity(Gravity.CENTER);

            column.addView(value);

            View bar = new View(this);

            int height = minutes[i] == 0
                    ? dp(4)
                    : Math.max(
                    dp(4),
                    Math.round(
                            dp(125) * minutes[i]
                                    / (float) scale
                    )
            );

            LinearLayout.LayoutParams barParams =
                    new LinearLayout.LayoutParams(
                            dp(22),
                            height
                    );

            barParams.setMargins(0, dp(6), 0, dp(8));

            bar.setLayoutParams(barParams);

            GradientDrawable background =
                    new GradientDrawable();

            background.setColor(
                    minutes[i] == 0 ? MUTED : GREEN
            );

            background.setCornerRadius(dp(5));

            bar.setBackground(background);

            column.addView(bar);

            TextView label = new TextView(this);

            label.setText(days[i]);
            label.setTextSize(10);
            label.setTextColor(DARK_GREEN);
            label.setGravity(Gravity.CENTER);

            column.addView(label);

            weeklyChartContainer.addView(column);
        }
    }

    private void loadSessionHistory() {

        sessionHistoryContainer.removeAllViews();

        try (Cursor cursor =
                     databaseHelper.getSessionHistory()) {

            if (!cursor.moveToFirst()) {

                TextView empty = new TextView(this);

                empty.setText(
                        "No focus sessions yet.\n"
                                + "Your progress will appear here."
                );

                empty.setTextColor(MUTED);
                empty.setTextSize(14);
                empty.setPadding(0, dp(16), 0, dp(16));

                sessionHistoryContainer.addView(empty);

                return;
            }

            do {

                int duration = cursor.getInt(1);
                String date = cursor.getString(2);
                String completedAt = cursor.getString(3);

                addHistoryRow(
                        duration,
                        date,
                        completedAt
                );

            } while (cursor.moveToNext());
        }
    }

    private void addHistoryRow(
            int duration,
            String date,
            String completedAt
    ) {

        LinearLayout row = new LinearLayout(this);

        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        row.setPadding(
                dp(16),
                dp(16),
                dp(16),
                dp(16)
        );

        GradientDrawable background =
                new GradientDrawable();

        background.setColor(LIGHT);
        background.setCornerRadius(dp(12));

        row.setBackground(background);

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        rowParams.setMargins(0, 0, 0, dp(10));

        row.setLayoutParams(rowParams);

        LinearLayout details = new LinearLayout(this);

        details.setOrientation(LinearLayout.VERTICAL);

        details.setLayoutParams(
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView title = new TextView(this);

        title.setText("Focus session");
        title.setTextColor(DARK_GREEN);
        title.setTextSize(15);
        title.setTypeface(null, Typeface.BOLD);

        details.addView(title);

        TextView subtitle = new TextView(this);

        String time = "";

        if (completedAt != null
                && completedAt.length() >= 16) {

            time = completedAt.substring(11, 16);
        }

        subtitle.setText(date + "  " + time);
        subtitle.setTextColor(MUTED);
        subtitle.setTextSize(12);

        details.addView(subtitle);

        row.addView(details);

        TextView durationText = new TextView(this);

        durationText.setText(duration + " min");
        durationText.setTextColor(GREEN);
        durationText.setTextSize(18);
        durationText.setTypeface(null, Typeface.BOLD);

        row.addView(durationText);

        sessionHistoryContainer.addView(row);
    }

    private int dp(float value) {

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