package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Small custom line icons for weather-detail tiles and life-index badges. */
public final class LineIconView extends View {
    public static final int THERMO = 0;
    public static final int DROP = 1;
    public static final int WIND = 2;
    public static final int GAUGE = 3;
    public static final int CLOUD = 4;
    public static final int EYE = 5;
    public static final int SUN = 6;
    public static final int RAIN = 7;
    public static final int CLOCK = 8;
    public static final int MOON = 9;
    public static final int CLOTHES = 10;
    public static final int SUNRISE = 11;
    public static final int UMBRELLA = 12;
    public static final int CAR = 13;
    public static final int HANGER = 14;
    public static final int DUMBBELL = 15;

    private final int kind;
    private int color;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    public LineIconView(Context c, int kind, int color) {
        super(c);
        this.kind = kind;
        this.color = color;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setColor(int c) { color = c; invalidate(); }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = resolveSize(Ui.dp(getContext(), 22), widthMeasureSpec);
        int h = resolveSize(Ui.dp(getContext(), 22), heightMeasureSpec);
        int s = Math.min(w, h);
        setMeasuredDimension(s, s);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float S = Math.min(getWidth(), getHeight());
        if (S <= 0) return;
        float u = S / 24f;
        canvas.save();
        canvas.translate((getWidth() - S) / 2f, (getHeight() - S) / 2f);
        canvas.scale(u, u); // draw in a 24x24 viewport
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f);

        switch (kind) {
            case THERMO:
                rect.set(10f, 3.2f, 14f, 16.5f);
                canvas.drawRoundRect(rect, 2f, 2f, p);
                canvas.drawCircle(12f, 18.2f, 3.6f, p);
                canvas.drawLine(12f, 7.5f, 12f, 15f, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(12f, 18.2f, 1.7f, p);
                break;
            case DROP:
                path.reset();
                path.moveTo(12f, 3f);
                path.cubicTo(8.3f, 8f, 5.2f, 11.8f, 5.2f, 15.2f);
                path.cubicTo(5.2f, 19.2f, 8.2f, 21.8f, 12f, 21.8f);
                path.cubicTo(15.8f, 21.8f, 18.8f, 19.2f, 18.8f, 15.2f);
                path.cubicTo(18.8f, 11.8f, 15.7f, 8f, 12f, 3f);
                path.close();
                canvas.drawPath(path, p);
                path.reset();
                path.moveTo(9.2f, 15.3f);
                path.cubicTo(9.2f, 17.2f, 10.3f, 18.4f, 11.8f, 18.7f);
                canvas.drawPath(path, p);
                break;
            case WIND:
                path.reset();
                path.moveTo(3f, 8.6f);
                path.lineTo(14f, 8.6f);
                path.cubicTo(18.3f, 8.6f, 18.3f, 3.2f, 14.4f, 3.2f);
                path.cubicTo(12.6f, 3.2f, 11.6f, 4.4f, 11.4f, 5.5f);
                path.moveTo(3f, 12.6f);
                path.lineTo(18f, 12.6f);
                path.cubicTo(22.1f, 12.6f, 22.1f, 18.6f, 17.8f, 18.6f);
                path.cubicTo(15.9f, 18.6f, 14.8f, 17.5f, 14.6f, 16.4f);
                path.moveTo(3f, 16.6f);
                path.lineTo(9.5f, 16.6f);
                path.cubicTo(12.7f, 16.6f, 12.7f, 21.2f, 9.7f, 21.2f);
                path.cubicTo(8.4f, 21.2f, 7.7f, 20.4f, 7.5f, 19.7f);
                canvas.drawPath(path, p);
                break;
            case GAUGE:
                rect.set(3.2f, 7.4f, 20.8f, 25f);
                canvas.drawArc(rect, 180f, 180f, false, p);
                canvas.drawLine(12f, 16.2f, 16.2f, 10.4f, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(12f, 16.2f, 1.8f, p);
                p.setStyle(Paint.Style.STROKE);
                canvas.drawLine(12f, 8.3f, 12f, 10f, p);
                canvas.drawLine(5.6f, 11.5f, 6.8f, 12.5f, p);
                canvas.drawLine(18.4f, 11.5f, 17.2f, 12.5f, p);
                break;
            case CLOUD:
                p.setStyle(Paint.Style.FILL);
                canvas.drawRoundRect(new RectF(4f, 12f, 20f, 18.5f), 3.2f, 3.2f, p);
                canvas.drawCircle(8.5f, 11f, 3.4f, p);
                canvas.drawCircle(12.4f, 9.6f, 4.2f, p);
                canvas.drawCircle(16.4f, 12f, 3.0f, p);
                break;
            case EYE:
                path.reset();
                path.moveTo(2.4f, 12f);
                path.quadTo(7.2f, 5.6f, 12f, 5.6f);
                path.quadTo(16.8f, 5.6f, 21.6f, 12f);
                path.quadTo(16.8f, 18.4f, 12f, 18.4f);
                path.quadTo(7.2f, 18.4f, 2.4f, 12f);
                path.close();
                canvas.drawPath(path, p);
                canvas.drawCircle(12f, 12f, 3.2f, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(12f, 12f, 1.3f, p);
                break;
            case SUN:
                canvas.drawCircle(12f, 12f, 4.2f, p);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    canvas.drawLine(12f + (float) Math.cos(a) * 6.4f, 12f + (float) Math.sin(a) * 6.4f,
                            12f + (float) Math.cos(a) * 8.9f, 12f + (float) Math.sin(a) * 8.9f, p);
                }
                break;
            case RAIN:
                canvas.restore();
                WeatherGlyph.draw(canvas, 61, true, getWidth() / 2f, getHeight() / 2f, S * 0.94f);
                return;
            case CLOCK:
                canvas.drawCircle(12f, 12f, 8.4f, p);
                canvas.drawLine(12f, 12f, 12f, 6.9f, p);
                canvas.drawLine(12f, 12f, 15.6f, 13.6f, p);
                break;
            case MOON:
                p.setStyle(Paint.Style.FILL);
                Path a = new Path();
                a.addCircle(12f, 12f, 8.2f, Path.Direction.CW);
                Path b = new Path();
                b.addCircle(16f, 8.6f, 7.2f, Path.Direction.CW);
                path.reset();
                path.op(a, b, Path.Op.DIFFERENCE);
                canvas.drawPath(path, p);
                break;
            case CLOTHES:
                path.reset();
                path.moveTo(8.8f, 4.2f);
                path.lineTo(4.8f, 5.9f);
                path.lineTo(2.8f, 9.7f);
                path.lineTo(6.0f, 11.4f);
                path.lineTo(7.4f, 9.4f);
                path.lineTo(7.4f, 20f);
                path.lineTo(16.6f, 20f);
                path.lineTo(16.6f, 9.4f);
                path.lineTo(18f, 11.4f);
                path.lineTo(21.2f, 9.7f);
                path.lineTo(19.2f, 5.9f);
                path.lineTo(15.2f, 4.2f);
                canvas.drawPath(path, p);
                path.reset();
                path.moveTo(8.8f, 4.2f);
                path.cubicTo(9.7f, 6.2f, 14.3f, 6.2f, 15.2f, 4.2f);
                canvas.drawPath(path, p);
                break;
            case SUNRISE:
                rect.set(7f, 12f, 17f, 22f);
                canvas.drawArc(rect, 180f, 180f, false, p);
                canvas.drawLine(3f, 17f, 21f, 17f, p);
                canvas.drawLine(7.62f, 12.62f, 6.34f, 11.34f, p);
                canvas.drawLine(12f, 10.8f, 12f, 9f, p);
                canvas.drawLine(16.38f, 12.62f, 17.66f, 11.34f, p);
                break;
            case UMBRELLA:
                p.setStyle(Paint.Style.FILL);
                path.reset();
                path.moveTo(3.2f, 12.3f);
                path.cubicTo(3.2f, 7f, 7f, 3.3f, 12f, 3.3f);
                path.cubicTo(17f, 3.3f, 20.8f, 7f, 20.8f, 12.3f);
                path.lineTo(17.9f, 10.9f);
                path.lineTo(15.2f, 12.3f);
                path.lineTo(12f, 10.9f);
                path.lineTo(8.8f, 12.3f);
                path.lineTo(6.1f, 10.9f);
                path.close();
                canvas.drawPath(path, p);
                p.setStyle(Paint.Style.STROKE);
                path.reset();
                path.moveTo(12f, 12.3f);
                path.lineTo(12f, 18.1f);
                path.cubicTo(12f, 19.4f, 11.2f, 20.2f, 10.1f, 20.2f);
                path.cubicTo(9f, 20.2f, 8.2f, 19.4f, 8.2f, 18.4f);
                canvas.drawPath(path, p);
                break;
            case CAR:
                rect.set(3.2f, 11f, 20.8f, 16.6f);
                canvas.drawRoundRect(rect, 2.2f, 2.2f, p);
                path.reset();
                path.moveTo(7.2f, 11f);
                path.lineTo(9f, 6.5f);
                path.quadTo(9.5f, 5.3f, 10.7f, 5.3f);
                path.lineTo(14.1f, 5.3f);
                path.quadTo(15.3f, 5.3f, 15.8f, 6.5f);
                path.lineTo(17.4f, 11f);
                canvas.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(7.7f, 17f, 1.9f, p);
                canvas.drawCircle(16.3f, 17f, 1.9f, p);
                p.setStyle(Paint.Style.STROKE);
                break;
            case HANGER:
                path.reset();
                path.moveTo(12f, 9f);
                path.lineTo(12f, 7.2f);
                path.cubicTo(12f, 5.3f, 14.6f, 4.4f, 16.1f, 6f);
                path.cubicTo(17.1f, 7f, 16.8f, 8.6f, 15.6f, 9.2f);
                canvas.drawPath(path, p);
                path.reset();
                path.moveTo(12f, 9f);
                path.lineTo(4f, 17.4f);
                path.quadTo(3.2f, 18.3f, 4.4f, 18.6f);
                path.lineTo(19.6f, 18.6f);
                path.quadTo(20.8f, 18.3f, 20f, 17.4f);
                path.close();
                canvas.drawPath(path, p);
                break;
            case DUMBBELL:
                p.setStyle(Paint.Style.FILL);
                canvas.drawRoundRect(new RectF(2.6f, 10.4f, 4.4f, 13.6f), 0.8f, 0.8f, p);
                canvas.drawRoundRect(new RectF(4.8f, 8.3f, 7.8f, 15.7f), 1.2f, 1.2f, p);
                canvas.drawRoundRect(new RectF(7.6f, 11.1f, 16.4f, 12.9f), 0.9f, 0.9f, p);
                canvas.drawRoundRect(new RectF(16.2f, 8.3f, 19.2f, 15.7f), 1.2f, 1.2f, p);
                canvas.drawRoundRect(new RectF(19.6f, 10.4f, 21.4f, 13.6f), 0.8f, 0.8f, p);
                p.setStyle(Paint.Style.STROKE);
                break;
            default:
                canvas.drawCircle(12f, 12f, 7f, p);
                break;
        }
        canvas.restore();
    }
}
