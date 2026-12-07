
package com.ascend.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.DashPathEffect;
import android.util.AttributeSet;
import android.view.View;

import java.util.Calendar;

public class DailyFlowView extends View {

    private final Paint paint =
            new Paint(Paint.ANTI_ALIAS_FLAG);

    private final DatabaseHelper databaseHelper;

    // Graph time labels - full 24 hours
    private final String[] times = {
            "12 AM", "6 AM", "12 PM",
            "6 PM", "12 AM"
    };

    // Database time format
    private final String[] sqlTimes = {
            "00:00:00", "06:00:00", "12:00:00",
            "18:00:00", "23:59:59"
    };

    // Dynamic graph data
    private final int[] today = new int[5];
    private final int[] yesterday = new int[5];

    // Temporary ideal progress across 24 hours
    private final int[] ideal = {
            0, 25, 50, 75, 100
    };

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

    // Convert dp into pixels
    private float dp(float value) {
        return value *
                getResources().getDisplayMetrics().density;
    }

    // Retrieve actual progress from SQLite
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

        // Get current device time
        Calendar calendar = Calendar.getInstance();

        currentMinutes =
                calendar.get(Calendar.HOUR_OF_DAY) * 60
                        + calendar.get(Calendar.MINUTE);

        // Get current dynamic progress
        currentProgress = databaseHelper.getTodayProgress();

        databaseHelper.close();

        // Redraw the graph
        invalidate();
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

        // Draw temporary ideal routine
        drawLineGraph(
                canvas, ideal, left, top,
                width, height, "#929991", true, 5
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

        // Calculate NOW position across 24 hours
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

        // Keep NOW label inside the graph
        float labelX = Math.max(
                left + dp(18),
                Math.min(nowX, right - dp(18))
        );

        // Draw NOW label background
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

    // Draw graph using straight lines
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
