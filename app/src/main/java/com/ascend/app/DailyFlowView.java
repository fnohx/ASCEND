
package com.ascend.app;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.DashPathEffect;
import android.util.AttributeSet;
import android.view.View;

import java.util.Calendar;
import java.util.ArrayList;
import java.util.Collections;

public class DailyFlowView extends View {

    private final Paint paint =
            new Paint(Paint.ANTI_ALIAS_FLAG);

    private final DatabaseHelper databaseHelper;

    private final String[] times = {
            "12 AM", "6 AM", "12 PM",
            "6 PM", "12 AM"
    };

    private final String[] sqlTimes = {
            "00:00:00", "06:00:00", "12:00:00",
            "18:00:00", "23:59:59"
    };

    private final int[] today = new int[5];
    private final int[] yesterday = new int[5];

    // Scheduled task times in minutes
    private final ArrayList<Integer> scheduledMinutes =
            new ArrayList<>();

    private int totalTasks;
    private int currentMinutes;
    private int currentProgress;

    public DailyFlowView(Context context) {
        this(context, null);
    }

    public DailyFlowView(Context context, AttributeSet attrs) {
        super(context, attrs);

        databaseHelper = new DatabaseHelper(context);

        refreshData();
    }

    private float dp(float value) {
        return value *
                getResources().getDisplayMetrics().density;
    }

    // Retrieve graph data from SQLite
    public void refreshData() {

        String todayDate = databaseHelper.getTodayDate();
        String yesterdayDate = databaseHelper.getYesterdayDate();

        for (int i = 0; i < times.length; i++) {

            today[i] = databaseHelper.getProgressAtTime(
                    todayDate, sqlTimes[i]
            );

            yesterday[i] = databaseHelper.getProgressAtTime(
                    yesterdayDate, sqlTimes[i]
            );
        }

        // Retrieve today's scheduled tasks
        scheduledMinutes.clear();
        totalTasks = 0;

        Cursor cursor = databaseHelper.getTodayTasks();

        try {

            int timeColumn =
                    cursor.getColumnIndexOrThrow("scheduled_time");

            while (cursor.moveToNext()) {

                totalTasks++;

                String scheduledTime =
                        cursor.getString(timeColumn);

                if (scheduledTime != null &&
                        !scheduledTime.isEmpty()) {

                    int minutes = convertTimeToMinutes(
                            scheduledTime
                    );

                    if (minutes >= 0) {
                        scheduledMinutes.add(minutes);
                    }
                }
            }

        } finally {
            cursor.close();
        }

        // Arrange scheduled times chronologically
        Collections.sort(scheduledMinutes);

        Calendar calendar = Calendar.getInstance();

        currentMinutes =
                calendar.get(Calendar.HOUR_OF_DAY) * 60
                        + calendar.get(Calendar.MINUTE);

        currentProgress =
                databaseHelper.getTodayProgress();

        databaseHelper.close();

        invalidate();
    }

    // Convert HH:mm:ss into minutes after midnight
    private int convertTimeToMinutes(String time) {

        try {

            String[] parts = time.split(":");

            int hours = Integer.parseInt(parts[0]);
            int minutes = Integer.parseInt(parts[1]);

            if (hours < 0 || hours > 23 ||
                    minutes < 0 || minutes > 59) {
                return -1;
            }

            return hours * 60 + minutes;

        } catch (Exception e) {
            return -1;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {

        super.onDraw(canvas);

        float left = dp(34);
        float right = getWidth() - dp(24);
        float top = dp(30);
        float bottom = getHeight() - dp(30);

        float width = right - left;
        float height = bottom - top;

        if (width <= 0 || height <= 0) {
            return;
        }

        // Draw horizontal grid lines
        paint.setPathEffect(null);
        paint.setStrokeWidth(dp(1));
        paint.setTextSize(dp(9));
        paint.setTextAlign(Paint.Align.RIGHT);

        for (int i = 0; i <= 4; i++) {

            float y = top + height * i / 4;
            int percentage = 100 - i * 25;

            paint.setColor(Color.parseColor("#DDE2D8"));

            canvas.drawLine(left, y, right, y, paint);

            paint.setColor(Color.parseColor("#66796D"));

            canvas.drawText(
                    percentage + "%",
                    left - dp(4),
                    y + dp(3),
                    paint
            );
        }

        // Draw real scheduled Ideal Flow
        drawIdealFlow(
                canvas, left, top, width, height
        );

        // Draw yesterday's progress
        drawLineGraph(
                canvas, yesterday, left, top,
                width, height, "#C49A52", true, 5
        );

        // Count time points already passed
        int points = 0;

        for (int i = 0; i < 5; i++) {

            int pointTime = i * 360;

            if (pointTime <= currentMinutes) {
                points++;
            }
        }

        // Draw today's progress
        drawLineGraph(
                canvas, today, left, top,
                width, height, "#547FA5", false, points
        );

        // Calculate NOW position
        float nowX = left + width *
                currentMinutes / 1440f;

        float nowY = bottom -
                height * currentProgress / 100f;

        // Connect last recorded point to NOW
        if (points > 0) {

            float lastX = left +
                    width * (points - 1) / 4f;

            float lastY = bottom -
                    height * today[points - 1] / 100f;

            paint.setColor(
                    Color.parseColor("#547FA5")
            );

            paint.setStrokeWidth(dp(2.5f));

            canvas.drawLine(
                    lastX, lastY, nowX, nowY, paint
            );
        }

        // Draw vertical NOW line
        paint.setColor(Color.parseColor("#879B83"));
        paint.setStrokeWidth(dp(1));

        paint.setPathEffect(
                new DashPathEffect(
                        new float[]{dp(4), dp(4)}, 0
                )
        );

        canvas.drawLine(
                nowX, top, nowX, bottom, paint
        );

        paint.setPathEffect(null);

        // Draw current progress dot
        paint.setColor(Color.WHITE);

        canvas.drawCircle(
                nowX, nowY, dp(6), paint
        );

        paint.setColor(Color.parseColor("#547FA5"));

        canvas.drawCircle(
                nowX, nowY, dp(4), paint
        );

        // Keep NOW label inside graph
        float labelX = Math.max(
                left + dp(18),
                Math.min(nowX, right - dp(18))
        );

        paint.setColor(Color.parseColor("#263D32"));

        canvas.drawRoundRect(
                labelX - dp(18),
                dp(2),
                labelX + dp(18),
                dp(22),
                dp(5),
                dp(5),
                paint
        );

        paint.setColor(Color.WHITE);
        paint.setTextSize(dp(10));
        paint.setTextAlign(Paint.Align.CENTER);

        canvas.drawText(
                "NOW", labelX, dp(16), paint
        );

        // Draw time labels
        paint.setColor(Color.parseColor("#66796D"));
        paint.setTextSize(dp(9));
        paint.setTextAlign(Paint.Align.CENTER);

        for (int i = 0; i < times.length; i++) {

            float x = left + width * i / 4f;

            canvas.drawText(
                    times[i],
                    x,
                    bottom + dp(20),
                    paint
            );
        }
    }

    // Draw planned progress using scheduled task times
    private void drawIdealFlow(
            Canvas canvas,
            float left,
            float top,
            float width,
            float height
    ) {

        // No scheduled tasks means no ideal line
        if (totalTasks == 0 ||
                scheduledMinutes.isEmpty()) {
            return;
        }

        float bottom = top + height;

        paint.setColor(Color.parseColor("#929991"));
        paint.setStrokeWidth(dp(2.5f));

        paint.setPathEffect(
                new DashPathEffect(
                        new float[]{dp(4), dp(4)}, 0
                )
        );

        float previousX = left;
        float previousY = bottom;

        int plannedTasks = 0;

        for (int minutes : scheduledMinutes) {

            float x = left +
                    width * minutes / 1440f;

            // Keep progress unchanged until scheduled time
            canvas.drawLine(
                    previousX, previousY,
                    x, previousY, paint
            );

            plannedTasks++;

            float percentage =
                    plannedTasks * 100f / totalTasks;

            float y = bottom -
                    height * percentage / 100f;

            // Increase planned progress
            canvas.drawLine(
                    x, previousY,
                    x, y, paint
            );

            previousX = x;
            previousY = y;
        }

        // Continue final planned progress until midnight
        canvas.drawLine(
                previousX, previousY,
                left + width, previousY, paint
        );

        paint.setPathEffect(null);
    }

    // Draw actual progress using straight lines
    private void drawLineGraph(
            Canvas canvas,
            int[] values,
            float left,
            float top,
            float width,
            float height,
            String color,
            boolean dashed,
            int points
    ) {

        paint.setColor(Color.parseColor(color));
        paint.setStrokeWidth(dp(2.5f));

        if (dashed) {

            paint.setPathEffect(
                    new DashPathEffect(
                            new float[]{dp(4), dp(4)}, 0
                    )
            );

        } else {
            paint.setPathEffect(null);
        }

        for (int i = 1; i < points; i++) {

            float x1 = left + width * (i - 1) / 4f;
            float x2 = left + width * i / 4f;

            float y1 = top + height *
                    (100 - values[i - 1]) / 100f;

            float y2 = top + height *
                    (100 - values[i]) / 100f;

            canvas.drawLine(
                    x1, y1, x2, y2, paint
            );
        }

        paint.setPathEffect(null);
    }
}
