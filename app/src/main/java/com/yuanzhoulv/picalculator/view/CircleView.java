package com.yuanzhoulv.picalculator.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class CircleView extends View {

    private static final int MIN_VERTICES = 3;
    private static final int MAX_VERTICES = 360;

    private final Paint refCirclePaint;
    private final Paint polygonStrokePaint;
    private final Paint polygonFillPaint;
    private final Paint spokePaint;
    private final Paint vertexDotPaint;
    private final Paint titlePaint;
    private final Paint countPaint;

    private int accentColor;
    private int currentVertices = MIN_VERTICES;
    private int targetVertices = MIN_VERTICES;
    private int totalDigits = 1;
    private int completedDigits = 0;
    private ValueAnimator vertexAnimator;

    public CircleView(Context context) { this(context, null); }

    public CircleView(Context context, AttributeSet attrs) {
        super(context, attrs);

        // MIUI blue
        accentColor = Color.rgb(24, 144, 255);

        refCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        refCirclePaint.setStyle(Paint.Style.STROKE);
        refCirclePaint.setStrokeWidth(2f);
        refCirclePaint.setColor(Color.argb(40, 128, 128, 128));
        refCirclePaint.setPathEffect(new android.graphics.DashPathEffect(new float[]{10, 6}, 0));

        polygonStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        polygonStrokePaint.setStyle(Paint.Style.STROKE);
        polygonStrokePaint.setStrokeWidth(3.5f);
        polygonStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        polygonStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        polygonStrokePaint.setColor(accentColor);

        polygonFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        polygonFillPaint.setStyle(Paint.Style.FILL);
        polygonFillPaint.setColor(Color.argb(15, 24, 144, 255));

        spokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        spokePaint.setStyle(Paint.Style.STROKE);
        spokePaint.setStrokeWidth(1f);
        spokePaint.setColor(Color.argb(50, 24, 144, 255));

        vertexDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        vertexDotPaint.setStyle(Paint.Style.FILL);
        vertexDotPaint.setColor(Color.argb(180, 24, 144, 255));

        titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.argb(120, 128, 128, 128));
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setTextSize(26f);

        countPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        countPaint.setColor(accentColor);
        countPaint.setTextAlign(Paint.Align.CENTER);
        countPaint.setTextSize(36f);
        countPaint.setFakeBoldText(true);
    }

    public void setProgress(int completedDigits, int totalDigits) {
        this.totalDigits = totalDigits;
        this.completedDigits = completedDigits;
        float fraction = totalDigits > 0 ? (float) completedDigits / totalDigits : 0f;
        // Map progress through a curve that makes early progress more visible
        float curved = (float) Math.pow(fraction, 0.6);
        int newTarget = MIN_VERTICES + (int) (curved * (MAX_VERTICES - MIN_VERTICES));
        newTarget = Math.max(MIN_VERTICES, Math.min(MAX_VERTICES, newTarget));
        if (newTarget != targetVertices) {
            animateToVertices(newTarget);
        }
    }

    public void reset() {
        completedDigits = 0;
        totalDigits = 1;
        currentVertices = MIN_VERTICES;
        targetVertices = MIN_VERTICES;
        if (vertexAnimator != null) vertexAnimator.cancel();
        invalidate();
    }

    private void animateToVertices(int newTarget) {
        if (vertexAnimator != null && vertexAnimator.isRunning()) vertexAnimator.cancel();
        int from = currentVertices;
        targetVertices = newTarget;
        vertexAnimator = ValueAnimator.ofInt(from, newTarget);
        vertexAnimator.setDuration(200);
        vertexAnimator.addUpdateListener(anim -> {
            currentVertices = (int) anim.getAnimatedValue();
            invalidate();
        });
        vertexAnimator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) - 28f;
        if (radius <= 0) return;

        // Reference dashed circle
        canvas.drawCircle(cx, cy, radius, refCirclePaint);

        // Draw polygon
        int vertices = Math.max(MIN_VERTICES, currentVertices);
        float[] vx = new float[vertices];
        float[] vy = new float[vertices];
        double angleOffset = -Math.PI / 2;

        for (int i = 0; i < vertices; i++) {
            double angle = angleOffset + 2 * Math.PI * i / vertices;
            vx[i] = cx + radius * (float) Math.cos(angle);
            vy[i] = cy + radius * (float) Math.sin(angle);
        }

        // Fill
        Path polyPath = new Path();
        polyPath.moveTo(vx[0], vy[0]);
        for (int i = 1; i < vertices; i++) polyPath.lineTo(vx[i], vy[i]);
        polyPath.close();
        canvas.drawPath(polyPath, polygonFillPaint);

        // Spokes (only when vertices are few enough to see them)
        if (vertices <= 36) {
            for (int i = 0; i < vertices; i++) {
                canvas.drawLine(cx, cy, vx[i], vy[i], spokePaint);
            }
        }

        // Outline
        canvas.drawPath(polyPath, polygonStrokePaint);

        // Vertex dots (visible when sparse)
        if (vertices <= 60) {
            float dotR = vertices <= 18 ? 5f : 3f;
            for (int i = 0; i < vertices; i++) {
                canvas.drawCircle(vx[i], vy[i], dotR, vertexDotPaint);
            }
        }

        // Center info text
        float textY = cy + 6f;
        if (completedDigits == 0) {
            canvas.drawText("π", cx, cy - 4f, countPaint);
            countPaint.setTextSize(28f);
            canvas.drawText("Ready", cx, cy + 30f, titlePaint);
            countPaint.setTextSize(36f);
        } else if (completedDigits >= totalDigits) {
            canvas.drawText("π", cx, cy - 8f, countPaint);
            titlePaint.setTextSize(24f);
            canvas.drawText("Complete", cx, cy + 24f, titlePaint);
            titlePaint.setTextSize(26f);
        } else {
            // Show vertex count
            String countStr = vertices + " sides";
            canvas.drawText(countStr, cx, textY, countPaint);
            titlePaint.setTextSize(24f);
            String progressStr = completedDigits + " / " + totalDigits + " digits";
            canvas.drawText(progressStr, cx, cy + 30f, titlePaint);
            titlePaint.setTextSize(26f);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        invalidate();
    }
}
