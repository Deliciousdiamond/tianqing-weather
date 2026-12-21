package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Horizontally scrolling hourly forecast columns; tapping a column selects it. */
public final class HourlyStripView extends View {
    public interface OnHourSelected { void onHourSelected(int index); }

    private List<Model.Hour> data = new ArrayList<>();
    private int unit = Units.TEMP_C;
    private int selected = 0;
    private int itemW;
    private OnHourSelected listener;
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public HourlyStripView(Context c) {
        super(c);
        itemW = Ui.dp(c, 64);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        bgPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(Ui.dp(c, 1));
        setClickable(true);
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }

    public void setData(List<Model.Hour> hours, int tempUnit) {
        data = hours == null ? new ArrayList<Model.Hour>() : new ArrayList<>(hours);
        unit = tempUnit;
        selected = 0;
        setContentDescription("逐小时天气预报，可左右滑动");
        requestLayout();
        invalidate();
    }

    public void setTempUnit(int tempUnit) { unit = tempUnit; invalidate(); }

    public void setSelectedIndex(int index) {
        if (data.isEmpty()) return;
        int v = Math.max(0, Math.min(data.size() - 1, index));
        if (v != selected) { selected = v; invalidate(); }
    }

    public void setOnHourSelectedListener(OnHourSelected l) { listener = l; }

    public int getItemWidth() { return itemW; }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = Math.max(1, data.size()) * itemW;
        int h = resolveSize(Ui.dp(getContext(), 122), heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (data.isEmpty()) return;
        int h = getHeight();
        for (int i = 0; i < data.size(); i++) {
            Model.Hour hr = data.get(i);
            float x = i * itemW;
            float cx = x + itemW / 2f;
            if (i == selected) {
                rect.set(x + Ui.dp(getContext(), 3), Ui.dp(getContext(), 2), x + itemW - Ui.dp(getContext(), 3), h - Ui.dp(getContext(), 2));
                bgPaint.setColor(0x1FFFFFFF);
                canvas.drawRoundRect(rect, Ui.dp(getContext(), 20), Ui.dp(getContext(), 20), bgPaint);
                strokePaint.setColor(0x47FFFFFF);
                canvas.drawRoundRect(rect, Ui.dp(getContext(), 20), Ui.dp(getContext(), 20), strokePaint);
            }
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setColor(i == 0 ? Ui.PRIMARY : Ui.TEXT_3);
            textPaint.setTypeface(Typeface.create(i == 0 ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
            textPaint.setTextSize(sp(11f));
            String label = i == 0 ? "现在" : shortHour(hr.time);
            canvas.drawText(label, cx, Ui.dp(getContext(), 22), textPaint);

            float gs = Ui.dp(getContext(), 36);
            WeatherGlyph.draw(canvas, hr.weatherCode, hr.isDay, cx, Ui.dp(getContext(), 52), gs);

            textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            textPaint.setColor(Ui.TEXT);
            textPaint.setTextSize(sp(17f));
            canvas.drawText(Units.tempText(hr.temperature, unit), cx, Ui.dp(getContext(), 91), textPaint);

            double prob = hr.precipitationProbability;
            textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            textPaint.setTextSize(sp(11f));
            if (Double.isNaN(prob)) {
                textPaint.setColor(Ui.TEXT_3);
                canvas.drawText("--", cx, Ui.dp(getContext(), 113), textPaint);
            } else {
                textPaint.setColor(prob >= 20 ? 0xFF8AD8FF : Ui.TEXT_3);
                canvas.drawText(Math.round(prob) + "%", cx, Ui.dp(getContext(), 113), textPaint);
            }
        }
    }

    private static String shortHour(String iso) {
        if (iso != null && iso.length() >= 16) return iso.substring(11, 16);
        return "";
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                return true;
            case MotionEvent.ACTION_UP:
                int idx = (int) (event.getX() / Math.max(1, itemW));
                idx = Math.max(0, Math.min(data.size() - 1, idx));
                performClick();
                if (idx != selected) {
                    selected = idx;
                    invalidate();
                    if (listener != null) listener.onHourSelected(idx);
                }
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
