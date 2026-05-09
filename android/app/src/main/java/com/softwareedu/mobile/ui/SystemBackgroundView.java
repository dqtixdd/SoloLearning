package com.softwareedu.mobile.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

public class SystemBackgroundView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SystemBackgroundView(Context context) {
        super(context);
        line.setStrokeWidth(SystemTheme.dp(context, 1));
        line.setColor(0x2443E7FF);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        paint.setShader(new LinearGradient(0, 0, 0, h, SystemTheme.BG_DEEP, SystemTheme.BG, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        int grid = SystemTheme.dp(getContext(), 34);
        for (int x = -grid; x < w + grid; x += grid) canvas.drawLine(x, 0, x + grid / 2f, h, line);
        for (int y = SystemTheme.dp(getContext(), 110); y < h; y += grid) canvas.drawLine(0, y, w, y + grid / 3f, line);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x1E43E7FF);
        canvas.drawOval(new RectF(-w * .2f, h * .42f, w * 1.2f, h * .78f), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(SystemTheme.dp(getContext(), 1));
        paint.setColor(0x3343E7FF);
        for (int i = 0; i < 9; i++) {
            float left = (i * 83) % Math.max(w, 1);
            float top = SystemTheme.dp(getContext(), 80 + (i * 67) % 520);
            canvas.drawRect(left, top, left + SystemTheme.dp(getContext(), 58 + i * 3), top + SystemTheme.dp(getContext(), 18), paint);
        }
    }
}
