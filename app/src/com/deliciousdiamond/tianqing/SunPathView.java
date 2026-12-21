package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;

/** Daylight arc with the current sun/moon position and sunrise/sunset times. */
public final class SunPathView extends View {
    private Model.Day day;
    private int utcOffsetSeconds;
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    public SunPathView(Context c) {
        super(c);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(Ui.dp(c, 2.2f));
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(Ui.dp(c, 1));
        markerPaint.setStyle(Paint.Style.FILL);
        dotPaint.setStyle(Paint.Style.FILL);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }

    public void setData(Model.Day d, int offsetSeconds) {
        day = d;
        utcOffsetSeconds = offsetSeconds;
        if (d != null) {
            setContentDescription("日出 " + TimeUtils.formatTime(d.sunrise) + "，日落 " + TimeUtils.formatTime(d.sunset));
        }
        invalidate();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = resolveSize(Ui.dp(getContext(), 280), widthMeasureSpec);
        int h = resolveSize(Ui.dp(getContext(), 150), heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0 || day == null) return;
        float padX = Ui.dp(getContext(), 18);
        float baseY = h - Ui.dp(getContext(), 40);
        float arcH = Math.min(Ui.dp(getContext(), 70), baseY - Ui.dp(getContext(), 12));
        arcRect.set(padX, baseY - arcH, w - padX, baseY + arcH);
        float cx = w / 2f;
        float rx = (w - 2 * padX) / 2f;

        // full daylight arc
        arcPaint.setShader(null);
        arcPaint.setColor(0x33FFFFFF);
        arcPaint.setStrokeWidth(Ui.dp(getContext(), 2.2f));
        canvas.drawArc(arcRect, 180f, 180f, false, arcPaint);

        java.time.LocalDateTime now = TimeUtils.nowAt(utcOffsetSeconds);
        float progress = TimeUtils.daylightProgress(day, now);
        boolean dayTime = TimeUtils.isDayAt(day, now);

        // completed part of the arc
        if (progress > 0.001f) {
            arcPaint.setShader(new LinearGradient(padX, 0, w - padX, 0,
                    new int[]{0xFF7FCFFF, 0xFFB5DDF4, 0xFFFFD36E}, null, Shader.TileMode.CLAMP));
            arcPaint.setStrokeWidth(Ui.dp(getContext(), 2.8f));
            canvas.drawArc(arcRect, 180f, 180f * progress, false, arcPaint);
            arcPaint.setShader(null);
        }

        // small guides along the arc
        dotPaint.setColor(0x40FFFFFF);
        for (int i = 0; i <= 4; i++) {
            double ang = Math.PI + Math.PI * (i / 4.0);
            float dx = cx + (float) Math.cos(ang) * rx;
            float dy = baseY + (float) Math.sin(ang) * arcH;
            canvas.drawCircle(dx, dy, Ui.dp(getContext(), 1.6f), dotPaint);
        }

        // horizon
        linePaint.setColor(0x1FFFFFFF);
        canvas.drawLine(padX - Ui.dp(getContext(), 8), baseY + Ui.dp(getContext(), 10), w - padX + Ui.dp(getContext(), 8), baseY + Ui.dp(getContext(), 10), linePaint);

        // marker
        double angle = Math.PI + Math.PI * progress;
        float mx = cx + (float) Math.cos(angle) * rx;
        float my = baseY + (float) Math.sin(angle) * arcH;
        if (dayTime) {
            markerPaint.setColor(0x40FFD36E);
            canvas.drawCircle(mx, my, Ui.dp(getContext(), 11), markerPaint);
            markerPaint.setColor(0xFFFFD36E);
            canvas.drawCircle(mx, my, Ui.dp(getContext(), 5), markerPaint);
            markerPaint.setColor(0x55FFFFFF);
            canvas.drawCircle(mx - Ui.dp(getContext(), 1.6f), my - Ui.dp(getContext(), 1.6f), Ui.dp(getContext(), 1.6f), markerPaint);
        } else {
            markerPaint.setColor(0x339FC7FF);
            canvas.drawCircle(mx, my, Ui.dp(getContext(), 10), markerPaint);
            markerPaint.setColor(0xFFDCE8FF);
            canvas.drawCircle(mx, my, Ui.dp(getContext(), 4.4f), markerPaint);
        }

        // sunrise / sunset labels
        textPaint.setTextSize(sp(11f));
        textPaint.setColor(Ui.TEXT_2);
        float labelY = h - Ui.dp(getContext(), 10);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("日出 " + TimeUtils.formatTime(day.sunrise), padX, labelY, textPaint);
        textPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("日落 " + TimeUtils.formatTime(day.sunset), w - padX, labelY, textPaint);
        textPaint.setTextAlign(Paint.Align.LEFT);
    }
}
