package com.softwareedu.mobile.ui;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import com.softwareedu.mobile.ProgressionModels.RankNode;

import java.util.ArrayList;
import java.util.List;

/** Duolingo-like vertical learning path, rendered in Solo/System style. */
public class LearningPathMapView extends View {
    public interface OnNodeTapListener { void onNodeTap(RankNode node); }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<RankNode> nodes = new ArrayList<>();
    private final List<NodeHit> hits = new ArrayList<>();
    private OnNodeTapListener listener;
    private int pressedIndex = -1;
    private long pressedAtMs = 0L;

    public LearningPathMapView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        setClickable(true);
        setFocusable(true);
        text.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    }

    public void setNodes(List<RankNode> nextNodes) {
        nodes.clear();
        if (nextNodes != null) nodes.addAll(nextNodes);
        invalidate();
    }

    public void setOnNodeTapListener(OnNodeTapListener listener) { this.listener = listener; }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        hits.clear();
        int w = getWidth();
        float center = w / 2f;
        float[] xs = {center - dp(76), center + dp(52), center, center + dp(84), center - dp(54), center + dp(42), center - dp(74), center};
        float top = dp(36);
        float gap = dp(106);

        drawConnector(canvas, xs, top, gap);

        int count = Math.min(nodes.size(), xs.length);
        for (int i = 0; i < count; i++) {
            float x = xs[i];
            float y = top + i * gap;
            float radius = isChest(i, nodes.get(i)) ? dp(38) : dp(34);
            hits.add(new NodeHit(i, x, y, radius + dp(14)));
            drawNode(canvas, nodes.get(i), i, x, y, radius);
        }

        drawScrollHint(canvas, w, top + Math.max(4, count - 1) * gap + dp(60));
    }

    private void drawConnector(Canvas canvas, float[] xs, float top, float gap) {
        int count = Math.min(nodes.size(), xs.length);
        if (count < 2) return;
        Path path = new Path();
        path.moveTo(xs[0], top);
        for (int i = 1; i < count; i++) path.lineTo(xs[i], top + i * gap);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(5));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0x3343E7FF);
        canvas.drawPath(path, paint);
        paint.setStrokeWidth(dp(2));
        paint.setColor(0x8843E7FF);
        canvas.drawPath(path, paint);
    }

    private void drawNode(Canvas canvas, RankNode node, int index, float x, float y, float r) {
        boolean current = node.state == RankNode.State.CURRENT;
        boolean completed = node.state == RankNode.State.COMPLETED;
        boolean locked = node.state == RankNode.State.LOCKED;
        boolean gated = node.state == RankNode.State.GATED;
        boolean pressed = index == pressedIndex && SystemClock.uptimeMillis() - pressedAtMs < 220;
        boolean chest = isChest(index, node);

        int base = completed ? SystemTheme.GREEN : current ? SystemTheme.CYAN : gated ? SystemTheme.GOLD : 0xFF263746;
        int edge = locked ? 0xFF4B5A64 : 0xFFFFFFFF;
        float scale = pressed ? 0.92f : 1f;
        r *= scale;

        paint.setStyle(Paint.Style.FILL);
        paint.setMaskFilter(new BlurMaskFilter(current ? dp(18) : dp(9), BlurMaskFilter.Blur.NORMAL));
        paint.setColor(current ? 0xAA43E7FF : completed ? 0x884AFFA1 : gated ? 0x88FFD166 : 0x33000000);
        canvas.drawCircle(x, y, r + dp(10), paint);
        paint.setMaskFilter(null);

        if (chest) drawChest(canvas, x, y, r, current || completed);
        else drawOrb(canvas, x, y, r, base, edge, locked, gated, completed, current);

        drawIcon(canvas, node, index, x, y, r, locked, gated, completed, chest);
        drawLabel(canvas, node, x, y + r + dp(23), current, locked);
    }

    private void drawOrb(Canvas canvas, float x, float y, float r, int base, int edge, boolean locked, boolean gated, boolean completed, boolean current) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(x - r * .35f, y - r * .4f, r * 1.4f, 0xFFFFFFFF, base, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, r, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(current ? dp(4) : dp(2));
        paint.setColor(edge);
        canvas.drawCircle(x, y, r, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x80FFFFFF);
        canvas.drawOval(new RectF(x - r * .52f, y - r * .58f, x + r * .05f, y - r * .08f), paint);
    }

    private void drawChest(Canvas canvas, float x, float y, float r, boolean active) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55000000);
        canvas.drawRoundRect(new RectF(x - r * .8f, y + r * .45f, x + r * .8f, y + r * .75f), dp(8), dp(8), paint);
        paint.setColor(active ? 0xFFFFD21F : 0xFF65717A);
        canvas.drawRoundRect(new RectF(x - r * .75f, y - r * .42f, x + r * .75f, y + r * .58f), dp(7), dp(7), paint);
        paint.setColor(active ? 0xFF8B4B00 : 0xFF2A333A);
        canvas.drawRect(x - r * .62f, y - r * .08f, x + r * .62f, y + r * .52f, paint);
        paint.setColor(active ? 0xFFFFF06A : 0xFF83909A);
        canvas.drawRect(x - r * .18f, y - r * .42f, x + r * .18f, y + r * .58f, paint);
        canvas.drawCircle(x, y + r * .08f, dp(6), paint);
    }

    private void drawIcon(Canvas canvas, RankNode node, int index, float x, float y, float r, boolean locked, boolean gated, boolean completed, boolean chest) {
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(chest ? dp(22) : dp(20));
        text.setColor(locked ? 0xFFC8D2DA : 0xFF03101B);
        String icon;
        if (chest) icon = "★";
        else if (locked) icon = "🔒";
        else if (gated) icon = "◆";
        else if (completed) icon = "✓";
        else if (index == 0) icon = "</>";
        else if (index == 1) icon = "C#";
        else if (index == 2) icon = "API";
        else icon = node.label;
        canvas.drawText(icon, x, y + dp(7), text);
    }

    private void drawLabel(Canvas canvas, RankNode node, float x, float y, boolean current, boolean locked) {
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(dp(11));
        text.setColor(current ? SystemTheme.CYAN : locked ? 0xFF718596 : SystemTheme.TEXT_MUTED);
        String label = node.goal == null ? "Lesson" : node.goal;
        if (label.length() > 18) label = label.substring(0, 17) + "…";
        canvas.drawText(label, x, y, text);
    }

    private void drawScrollHint(Canvas canvas, int w, float y) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(3));
        paint.setColor(0x8843E7FF);
        float x = w - dp(45);
        RectF box = new RectF(x - dp(25), y - dp(24), x + dp(25), y + dp(24));
        canvas.drawRoundRect(box, dp(14), dp(14), paint);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(dp(24));
        text.setColor(SystemTheme.CYAN);
        canvas.drawText("↓", x, y + dp(9), text);
    }

    private boolean isChest(int index, RankNode node) {
        return index == 3 || (node.reward != null && node.reward.toLowerCase().contains("challenge"));
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            pressedIndex = hitIndex(event.getX(), event.getY());
            pressedAtMs = SystemClock.uptimeMillis();
            invalidate();
            return pressedIndex >= 0 || super.onTouchEvent(event);
        }
        if (event.getAction() == MotionEvent.ACTION_UP) {
            int hit = hitIndex(event.getX(), event.getY());
            if (hit >= 0 && hit == pressedIndex && hit < nodes.size() && listener != null) listener.onNodeTap(nodes.get(hit));
            pressedIndex = -1;
            invalidate();
            return hit >= 0 || super.onTouchEvent(event);
        }
        if (event.getAction() == MotionEvent.ACTION_CANCEL) {
            pressedIndex = -1;
            invalidate();
        }
        return super.onTouchEvent(event);
    }

    private int hitIndex(float x, float y) {
        for (NodeHit hit : hits) {
            float dx = x - hit.x;
            float dy = y - hit.y;
            if (dx * dx + dy * dy <= hit.radius * hit.radius) return hit.index;
        }
        return -1;
    }

    private int dp(float value) { return SystemTheme.dp(getContext(), value); }

    private static final class NodeHit {
        final int index;
        final float x, y, radius;
        NodeHit(int index, float x, float y, float radius) { this.index = index; this.x = x; this.y = y; this.radius = radius; }
    }
}
