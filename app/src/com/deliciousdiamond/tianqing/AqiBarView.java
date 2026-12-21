package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Six-band air-quality scale from 0 to 500 with a movable marker. */
public final class AqiBarView extends View {
    private double aqi = Double.NaN;
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final int[] colors = {0xFF7EE2A8, 0xFFF5D66B, 0xFFF5A15D, 0xFFF07C76, 0xFFC09AF0, 0xFFE98AA9};
    private final float[] stops = {0f, 0.1f, 0.2f, 0.3f, 0.4f, 0.6f, 1f};

    public AqiBarView(Context c) {
        super(c);
        barPaint.setStyle(Paint.Style.FILL);
        trackPaint.setStyle(Paint.Style.FILL);
        markerPaint.setStyle(Paint.Style.FILL);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setAqi(double value) {
        aqi = value;
        setContentDescription(Double.isNaN(value) ? "暂无空气质量指数" : "空气质量指数 " + Math.round(value));
        invalidate();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = resolveSize(Ui.dp(getContext(), 240), widthMeasureSpec);
        int h = resolveSize(Ui.dp(getContext(), 22), heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float trackH = Ui.dp(getContext(), 10);
        float top = (h - trackH) / 2f;
        rect.set(0, top, w, top + trackH);
        if (Double.isNaN(aqi)) {
            trackPaint.setColor(0x26FFFFFF);
            canvas.drawRoundRect(rect, trackH / 2f, trackH / 2f, trackPaint);
            return;
        }
        int[] gradient = {colors[0], colors[0], colors[1], colors[1], colors[2], colors[2], colors[3], colors[3], colors[4], colors[4], colors[5], colors[5], colors[5]};
        float[] pos = {0f, 0.1f, 0.1f, 0.2f, 0.2f, 0.3f, 0.3f, 0.4f, 0.4f, 0.6f, 0.6f, 1f, 1f};
        barPaint.setShader(new LinearGradient(0, 0, w, 0, gradient, pos, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, trackH / 2f, trackH / 2f, barPaint);
        barPaint.setShader(null);
        float frac = (float) Math.max(0, Math.min(1, aqi / 500.0));
        float mx = frac * w;
        markerPaint.setColor(0x99000000);
        canvas.drawCircle(mx, h / 2f, Ui.dp(getContext(), 7.5f), markerPaint);
        markerPaint.setColor(0xFFFFFFFF);
        canvas.drawCircle(mx, h / 2f, Ui.dp(getContext(), 5.6f), markerPaint);
        markerPaint.setColor(0xFF17212E);
        canvas.drawCircle(mx, h / 2f, Ui.dp(getContext(), 2f), markerPaint);
    }
}
