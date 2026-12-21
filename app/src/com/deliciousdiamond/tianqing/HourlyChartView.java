package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** 24-hour temperature curve with probability bars, scrubbing and a selected-hour marker. */
public final class HourlyChartView extends View {
    public interface OnHourSelected { void onHourSelected(int index); }

    private List<Model.Hour> data = new ArrayList<>();
    private int unit = Units.TEMP_C;
    private int selected = 0;
    private OnHourSelected listener;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private final Path linePath = new Path();
    private final Path fillPath = new Path();

    private float[] px;
    private float[] py;
    private float chartLeft, chartRight, chartTop, chartBottom;
    private boolean hasData;

    public HourlyChartView(Context c) {
        super(c);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(Ui.dp(c, 1));
        gridPaint.setColor(0x14FFFFFF);
        barPaint.setStyle(Paint.Style.FILL);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(Ui.dp(c, 2.4f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        dotPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextSize(sp(10.5f));
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        markPaint.setStyle(Paint.Style.FILL);
        barTrackPaint.setStyle(Paint.Style.FILL);
        setClickable(true);
        setFocusable(true);
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }

    public void setData(List<Model.Hour> hours, int tempUnit) {
        data = hours == null ? new ArrayList<Model.Hour>() : new ArrayList<>(hours);
        unit = tempUnit;
        selected = 0;
        hasData = data.size() >= 2;
        if (hasData) {
            setContentDescription("未来二十四小时温度趋势与降水概率图，可点按查看某个小时");
        }
        invalidate();
    }

    public void setTempUnit(int tempUnit) { unit = tempUnit; invalidate(); }

    public void setSelectedIndex(int index) {
        if (data.isEmpty()) return;
        int v = Math.max(0, Math.min(data.size() - 1, index));
        if (v != selected) { selected = v; invalidate(); }
    }

    public int getSelectedIndex() { return selected; }

    public void setOnHourSelectedListener(OnHourSelected l) { listener = l; }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredW = Ui.dp(getContext(), 300);
        int desiredH = Ui.dp(getContext(), 196);
        int w = resolveSize(desiredW, widthMeasureSpec);
        int h = resolveSize(desiredH, heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (!hasData) {
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setColor(Ui.TEXT_3);
            canvas.drawText("暂无逐小时数据", w / 2f, h / 2f, textPaint);
            return;
        }
        chartLeft = Ui.dp(getContext(), 6);
        chartRight = w - Ui.dp(getContext(), 6);
        chartTop = Ui.dp(getContext(), 16);
        chartBottom = h - Ui.dp(getContext(), 28);
        float chartW = chartRight - chartLeft;
        float chartH = chartBottom - chartTop;
        int n = data.size();
        px = new float[n];
        py = new float[n];
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            double v = Units.tempValue(data.get(i).temperature, unit);
            if (Double.isNaN(v)) v = (min == Double.MAX_VALUE) ? 0 : min;
            if (v < min) min = v;
            if (v > max) max = v;
            px[i] = chartLeft + chartW * i / (float) (n - 1);
        }
        if (max - min < 4.0) {
            double mid = (max + min) / 2.0;
            min = mid - 2.0;
            max = mid + 2.0;
        }
        double span = max - min;
        double low = min - span * 0.16;
        double high = max + span * 0.16;
        double total = high - low;
        for (int i = 0; i < n; i++) {
            double v = Units.tempValue(data.get(i).temperature, unit);
            if (Double.isNaN(v)) v = min;
            py[i] = chartTop + (float) ((high - v) / total) * (chartH - Ui.dp(getContext(), 12)) + Ui.dp(getContext(), 6);
        }

        // horizontal guides
        for (int k = 0; k < 4; k++) {
            float y = chartTop + chartH * k / 3f;
            canvas.drawLine(chartLeft, y, chartRight, y, gridPaint);
        }

        // precipitation probability bars, anchored at the bottom
        float barMax = chartH * 0.26f;
        float barW = Math.min(Ui.dp(getContext(), 7), chartW / n * 0.44f);
        float probMax = 0;
        for (Model.Hour hr : data) if (!Double.isNaN(hr.precipitationProbability)) probMax = Math.max(probMax, (float) hr.precipitationProbability);
        barTrackPaint.setColor(0x0FFFFFFF);
        barRect.set(chartLeft, chartBottom - barMax, chartRight, chartBottom);
        canvas.drawRoundRect(barRect, barW, barW, barTrackPaint);
        for (int i = 0; i < n; i++) {
            double prob = data.get(i).precipitationProbability;
            if (Double.isNaN(prob) || prob <= 0) continue;
            float bh = Math.max(Ui.dp(getContext(), 2), (float) (prob / 100.0) * barMax);
            barPaint.setColor(i == selected ? 0xCC8AD8FF : 0x668AD8FF);
            float left = px[i] - barW / 2f;
            barRect.set(left, chartBottom - bh, left + barW, chartBottom);
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint);
        }

        // gradient below temperature curve
        linePath.reset();
        smooth(linePath, px, py);
        fillPath.set(linePath);
        fillPath.lineTo(px[n - 1], chartBottom);
        fillPath.lineTo(px[0], chartBottom);
        fillPath.close();
        fillPaint.setShader(new LinearGradient(0, chartTop, 0, chartBottom,
                new int[]{0x4D8AD8FF, 0x1A8AD8FF, 0x008AD8FF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(fillPath, fillPaint);

        linePaint.setShader(new LinearGradient(chartLeft, 0, chartRight, 0,
                new int[]{0xFF8EDCFF, 0xFFD6ECFF, 0xFFFFE0A0}, null, Shader.TileMode.CLAMP));
        canvas.drawPath(linePath, linePaint);
        linePaint.setShader(null);

        // dots and selected marker
        for (int i = 0; i < n; i++) {
            if (i % 3 == 0 && i != selected) {
                dotPaint.setColor(0xCCB7E6FF);
                canvas.drawCircle(px[i], py[i], Ui.dp(getContext(), 2.2f), dotPaint);
            }
        }
        float sx = px[selected], sy = py[selected];
        markPaint.setColor(0x33FFFFFF);
        canvas.drawRect(sx - Ui.dp(getContext(), 0.5f), chartTop, sx + Ui.dp(getContext(), 0.5f), chartBottom, markPaint);
        dotPaint.setColor(0x408AD8FF);
        canvas.drawCircle(sx, sy, Ui.dp(getContext(), 8), dotPaint);
        dotPaint.setColor(Color.WHITE);
        canvas.drawCircle(sx, sy, Ui.dp(getContext(), 3.6f), dotPaint);
        dotPaint.setColor(0xFF3C91BD);
        canvas.drawCircle(sx, sy, Ui.dp(getContext(), 1.8f), dotPaint);

        // x labels
        textPaint.setColor(Ui.TEXT_3);
        textPaint.setTextSize(sp(10.5f));
        float baseline = h - Ui.dp(getContext(), 7);
        int[] labelIdx;
        if (n <= 6) {
            labelIdx = new int[n];
            for (int i = 0; i < n; i++) labelIdx[i] = i;
        } else {
            labelIdx = new int[]{0, n / 4, n / 2, (n * 3) / 4, n - 1};
        }
        for (int k = 0; k < labelIdx.length; k++) {
            int i = labelIdx[k];
            String label = i == 0 ? "现在" : shortHour(data.get(i).time);
            if (k == 0) {
                textPaint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(label, px[i], baseline, textPaint);
            } else if (k == labelIdx.length - 1) {
                textPaint.setTextAlign(Paint.Align.RIGHT);
                canvas.drawText(label, px[i], baseline, textPaint);
            } else {
                textPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(label, px[i], baseline, textPaint);
            }
        }
        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    private static String shortHour(String iso) {
        if (iso != null && iso.length() >= 16) return iso.substring(11, 16);
        return "";
    }

    private static void smooth(Path path, float[] xs, float[] ys) {
        int n = xs.length;
        path.moveTo(xs[0], ys[0]);
        for (int i = 0; i < n - 1; i++) {
            float x0 = xs[Math.max(0, i - 1)], y0 = ys[Math.max(0, i - 1)];
            float x1 = xs[i], y1 = ys[i];
            float x2 = xs[i + 1], y2 = ys[i + 1];
            float x3 = xs[Math.min(n - 1, i + 2)], y3 = ys[Math.min(n - 1, i + 2)];
            float c1x = x1 + (x2 - x0) / 6f, c1y = y1 + (y2 - y0) / 6f;
            float c2x = x2 - (x3 - x1) / 6f, c2y = y2 - (y3 - y1) / 6f;
            path.cubicTo(c1x, c1y, c2x, c2y, x2, y2);
        }
    }

    private void selectFromTouch(float x) {
        if (!hasData || px == null) return;
        float chartW = chartRight - chartLeft;
        float frac = (x - chartLeft) / chartW;
        int idx = Math.round(frac * (data.size() - 1));
        idx = Math.max(0, Math.min(data.size() - 1, idx));
        if (idx != selected) {
            selected = idx;
            invalidate();
            if (listener != null) listener.onHourSelected(idx);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (!hasData) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (px == null) px = new float[data.size()];
                if (chartRight <= chartLeft) {
                    chartLeft = Ui.dp(getContext(), 6);
                    chartRight = getWidth() - Ui.dp(getContext(), 6);
                }
                selectFromTouch(event.getX());
                return true;
            case MotionEvent.ACTION_MOVE:
                selectFromTouch(event.getX());
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }
}
