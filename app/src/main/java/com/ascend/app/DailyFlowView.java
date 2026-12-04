
package com.ascend.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.DashPathEffect;
import android.util.AttributeSet;
import android.view.View;

public class DailyFlowView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public DailyFlowView(Context context) {
        super(context);
    }

    public DailyFlowView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public DailyFlowView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float left = dp(20);
        float right = getWidth() - dp(20);
        float top = dp(28);
        float bottom = getHeight() - dp(30);

        float width = right - left;
        float height = bottom - top;
        float center = top + height / 2;

        // Horizontal grid lines
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(Color.parseColor("#DDE2D8"));
        paint.setPathEffect(null);

        for (int i = 0; i <= 4; i++) {
            float y = top + (height / 4) * i;
            canvas.drawLine(left, y, right, y, paint);
        }

        // Ideal routine baseline
        paint.setColor(Color.parseColor("#929991"));
        paint.setStrokeWidth(dp(1.5f));
        paint.setPathEffect(
                new DashPathEffect(new float[]{dp(5), dp(5)}, 0)
        );

        canvas.drawLine(left, center, right, center, paint);

        // Yesterday's routine
        float[] yesterday = {
                0.50f, 0.70f, 0.35f,
                0.60f, 0.30f, 0.50f
        };

        drawCurve(canvas, yesterday, left, top,
                width, height, 5,
                "#C49A52", true);

        // Today's routine
        float[] today = {
                0.50f, 0.25f, 0.65f, 0.20f
        };

        drawCurve(canvas, today, left, top,
                width, height, 5,
                "#547FA5", false);

        // Current position
        float nowX = left + width * 3 / 5;
        float nowY = top + height * today[today.length - 1];

        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.parseColor("#879B83"));
        paint.setStrokeWidth(dp(1));

        paint.setPathEffect(
                new DashPathEffect(new float[]{dp(4), dp(4)}, 0)
        );

        canvas.drawLine(nowX, top, nowX, bottom, paint);

        // Current position dot
        paint.setPathEffect(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);

        canvas.drawCircle(nowX, nowY, dp(6), paint);

        paint.setColor(Color.parseColor("#547FA5"));
        canvas.drawCircle(nowX, nowY, dp(4), paint);

        // NOW label
        paint.setColor(Color.parseColor("#263D32"));

        canvas.drawRoundRect(
                nowX - dp(20),
                dp(2),
                nowX + dp(20),
                dp(22),
                dp(6),
                dp(6),
                paint
        );

        paint.setColor(Color.WHITE);
        paint.setTextSize(dp(10));
        paint.setTextAlign(Paint.Align.CENTER);

        canvas.drawText("NOW", nowX, dp(16), paint);

        // Time labels
        String[] times = {
                "6 AM", "9 AM", "12 PM",
                "3 PM", "6 PM", "9 PM"
        };

        paint.setColor(Color.parseColor("#66796D"));
        paint.setTextSize(dp(9));

        for (int i = 0; i < times.length; i++) {
            float x = left + width * i / (times.length - 1);

            canvas.drawText(
                    times[i],
                    x,
                    bottom + dp(20),
                    paint
            );
        }
    }

    private void drawCurve(
            Canvas canvas,
            float[] values,
            float left,
            float top,
            float width,
            float height,
            int intervals,
            String color,
            boolean dashed
    ) {

        Path path = new Path();

        float step = width / intervals;

        path.moveTo(left, top + values[0] * height);

        for (int i = 1; i < values.length; i++) {

            float previousX = left + step * (i - 1);
            float previousY = top + values[i - 1] * height;

            float currentX = left + step * i;
            float currentY = top + values[i] * height;

            float middleX = (previousX + currentX) / 2;

            path.cubicTo(
                    middleX, previousY,
                    middleX, currentY,
                    currentX, currentY
            );
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(dashed ? 2 : 2.8f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Color.parseColor(color));

        if (dashed) {
            paint.setPathEffect(
                    new DashPathEffect(
                            new float[]{dp(4), dp(5)}, 0
                    )
            );
        } else {
            paint.setPathEffect(null);
        }

        canvas.drawPath(path, paint);
        paint.setPathEffect(null);
    }
}
