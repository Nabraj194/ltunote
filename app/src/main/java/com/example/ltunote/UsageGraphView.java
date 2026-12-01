package com.example.ltunote;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class UsageGraphView extends View {

    private Paint barPaint;
    private Paint gridPaint;
    private Paint textPaint;
    private Paint activeBarPaint;
    private RectF barRect;

    private final String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
    private final float[] usageValues = {45f, 65f, 80f, 92f, 70f, 85f, 98f};

    public UsageGraphView(Context context) {
        super(context);
        init();
    }

    public UsageGraphView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public UsageGraphView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        barRect = new RectF();

        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setColor(Color.parseColor("#38BDF8"));

        activeBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        activeBarPaint.setColor(Color.parseColor("#1565C0"));

        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(Color.parseColor("#CBD5E1"));
        gridPaint.setStrokeWidth(2f);
        gridPaint.setStyle(Paint.Style.STROKE);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#64748B"));
        textPaint.setTextSize(28f);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();

        if (width == 0 || height == 0) return;

        float paddingLeft = 30f;
        float paddingRight = 30f;
        float paddingTop = 30f;
        float paddingBottom = 50f;

        float graphHeight = height - paddingTop - paddingBottom;
        float graphWidth = width - paddingLeft - paddingRight;

        canvas.drawLine(paddingLeft, height - paddingBottom, width - paddingRight, height - paddingBottom, gridPaint);

        int count = days.length;
        float barWidth = graphWidth / (count * 2);

        for (int i = 0; i < count; i++) {
            float x = paddingLeft + (i * 2 + 1) * barWidth;
            float val = usageValues[i];
            float barH = (val / 100f) * graphHeight;

            float top = height - paddingBottom - barH;
            float bottom = height - paddingBottom;

            barRect.set(x - barWidth / 2, top, x + barWidth / 2, bottom);

            if (i == count - 1) {
                canvas.drawRoundRect(barRect, 10f, 10f, activeBarPaint);
            } else {
                canvas.drawRoundRect(barRect, 10f, 10f, barPaint);
            }

            canvas.drawText(days[i], x, height - 12f, textPaint);
        }
    }
}
