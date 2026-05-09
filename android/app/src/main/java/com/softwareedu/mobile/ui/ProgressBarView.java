package com.softwareedu.mobile.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class ProgressBarView extends View {
    private int percent;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ProgressBarView(Context context) { super(context); setMinimumHeight(SystemTheme.dp(context, 16)); }
    public void setBackendPercent(int percent) { this.percent = Math.max(0, Math.min(100, percent)); invalidate(); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), SystemTheme.dp(getContext(), 16));
    }

    @Override protected void onDraw(Canvas canvas) {
        float r = getHeight() / 2f;
        paint.setColor(0x3320AADC);
        canvas.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), r, r, paint);
        paint.setColor(SystemTheme.CYAN);
        canvas.drawRoundRect(new RectF(0, 0, getWidth() * percent / 100f, getHeight()), r, r, paint);
    }
}
