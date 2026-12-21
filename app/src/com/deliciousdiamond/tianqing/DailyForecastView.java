package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Custom-drawn daily forecast list with temperature-range bars and tap-for-detail. */
public final class DailyForecastView extends View {
    public interface OnDayClick { void onDayClick(int index, Model.Day day); }

    private List<Model.Day> days = new ArrayList<>();
    private LocalDate today = LocalDate.now();
    private int unit = Units.TEMP_C;
    private int showCount = 7;
    private double currentTemp = Double.NaN;
    private double globalMin, globalMax;
    private boolean hasData;
    private OnDayClick listener;

    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF seg = new RectF();
    private float downX, downY;
    private int downIndex = -1;
    private final int touchSlop;

    public DailyForecastView(Context c) {
        super(c);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        shapePaint.setStyle(Paint.Style.FILL);
        linePaint.setStyle(Paint.Style.FILL);
        barPaint.setStyle(Paint.Style.FILL);
        markerPaint.setStyle(Paint.Style.FILL);
        touchSlop = ViewConfiguration.get(c).getScaledTouchSlop();
        setClickable(true);
        setFocusable(true);
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }

    public void setData(List<Model.Day> list, LocalDate todayDate, int tempUnit, double currentTempC) {
        days = list == null ? new ArrayList<Model.Day>() : new ArrayList<>(list);
        today = todayDate == null ? LocalDate.now() : todayDate;
        unit = tempUnit;
        currentTemp = currentTempC;
        showCount = Math.min(showCount, Math.max(1, days.size()));
        hasData = !days.isEmpty();
        globalMin = Double.MAX_VALUE;
        globalMax = -Double.MAX_VALUE;
        for (Model.Day d : days) {
            if (!Double.isNaN(d.temperatureMin)) globalMin = Math.min(globalMin, Units.tempValue(d.temperatureMin, unit));
            if (!Double.isNaN(d.temperatureMax)) globalMax = Math.max(globalMax, Units.tempValue(d.temperatureMax, unit));
        }
        if (globalMin == Double.MAX_VALUE) { globalMin = 0; globalMax = 10; }
        if (globalMax - globalMin < 1) globalMax = globalMin + 1;
        setContentDescription("未来多日天气预报，点按某一天查看详情");
        requestLayout();
        invalidate();
    }

    public void setShowCount(int count) {
        int v = Math.max(1, Math.min(days.size(), count));
        if (v != showCount) {
            showCount = v;
            requestLayout();
            invalidate();
        }
    }

    public int getShowCount() { return showCount; }

    public void setTempUnit(int tempUnit) { unit = tempUnit; invalidate(); }

    public void setOnDayClickListener(OnDayClick l) { listener = l; }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = resolveSize(Ui.dp(getContext(), 300), widthMeasureSpec);
        int rows = hasData ? Math.max(1, Math.min(showCount, days.size())) : 1;
        int desiredH = rows * Ui.dp(getContext(), 54);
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
            textPaint.setTextSize(sp(13));
            canvas.drawText("暂无逐日预报", w / 2f, h / 2f, textPaint);
            return;
        }
        float rowH = Ui.dp(getContext(), 54);
        int count = Math.min(showCount, days.size());
        float padX = Ui.dp(getContext(), 8);
        float innerW = w - padX * 2;
        float xDay = padX;
        float colDay = innerW * 0.15f;
        float colIcon = innerW * 0.10f;
        float colCond = innerW * 0.17f;
        float colWater = innerW * 0.10f;
        float colTemp = innerW * 0.21f;
        float colBar = innerW - colDay - colIcon - colCond - colWater - colTemp;
        float xIcon = xDay + colDay;
        float xCond = xIcon + colIcon;
        float xWater = xCond + colCond;
        float xBar = xWater + colWater;
        float xTemp = w - padX - colTemp;
        float barLeft = xBar + Ui.dp(getContext(), 5);
        float barRight = xTemp - Ui.dp(getContext(), 7);
        if (barRight - barLeft < Ui.dp(getContext(), 12)) {
            // Extremely narrow screens: protect the bar from collapsing.
            barRight = barLeft + Ui.dp(getContext(), 12);
        }
        LinearGradient barShader = new LinearGradient(barLeft, 0, barRight, 0,
                new int[]{0xFF6FC3F2, 0xFF9ED6D6, 0xFFFFD36E, 0xFFFFAE68},
                new float[]{0f, 0.36f, 0.72f, 1f}, Shader.TileMode.CLAMP);

        for (int i = 0; i < count; i++) {
            Model.Day d = days.get(i);
            float top = i * rowH;
            float cy = top + rowH / 2f;
            boolean isToday = i == 0;
            if (isToday) {
                rect.set(0, top + Ui.dp(getContext(), 1), w, top + rowH - Ui.dp(getContext(), 1));
                shapePaint.setColor(0x14FFFFFF);
                canvas.drawRoundRect(rect, Ui.dp(getContext(), 18), Ui.dp(getContext(), 18), shapePaint);
            }
            LocalDate date = TimeUtils.parseDate(d.date);
            String dayName = TimeUtils.dayName(date, today);
            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            textPaint.setTextSize(sp(14));
            textPaint.setColor(Ui.TEXT);
            canvas.drawText(dayName, xDay, cy - Ui.dp(getContext(), 3), textPaint);
            textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            textPaint.setTextSize(sp(10));
            textPaint.setColor(Ui.TEXT_3);
            String dateText = date == null ? "" : String.format(java.util.Locale.US, "%02d/%02d", date.getMonthValue(), date.getDayOfMonth());
            canvas.drawText(dateText, xDay, cy + Ui.dp(getContext(), 14), textPaint);

            float iconSize = Ui.dp(getContext(), 30);
            WeatherGlyph.draw(canvas, d.weatherCode, true, xIcon + colIcon / 2f, cy, iconSize);

            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            textPaint.setTextSize(sp(11.5f));
            textPaint.setColor(Ui.TEXT_2);
            String cond = ellipsize(textPaint, WeatherCodes.shortLabel(d.weatherCode), colCond - Ui.dp(getContext(), 2));
            canvas.drawText(cond, xCond + colCond / 2f, cy + Ui.dp(getContext(), 4), textPaint);

            textPaint.setTextSize(sp(11));
            if (Double.isNaN(d.precipitationProbabilityMax)) {
                textPaint.setColor(Ui.TEXT_3);
                canvas.drawText("--", xWater + colWater / 2f, cy + Ui.dp(getContext(), 4), textPaint);
            } else {
                textPaint.setColor(d.precipitationProbabilityMax >= 20 ? 0xFF8AD8FF : Ui.TEXT_3);
                canvas.drawText(Math.round(d.precipitationProbabilityMax) + "%", xWater + colWater / 2f, cy + Ui.dp(getContext(), 4), textPaint);
            }

            float barH = Ui.dp(getContext(), 5);
            rect.set(barLeft, cy - barH / 2f, barRight, cy + barH / 2f);
            shapePaint.setColor(0x1FFFFFFF);
            canvas.drawRoundRect(rect, barH / 2f, barH / 2f, shapePaint);
            if (!Double.isNaN(d.temperatureMin) && !Double.isNaN(d.temperatureMax)) {
                float lo = (float) ((Units.tempValue(d.temperatureMin, unit) - globalMin) / (globalMax - globalMin));
                float hi = (float) ((Units.tempValue(d.temperatureMax, unit) - globalMin) / (globalMax - globalMin));
                lo = Math.max(0f, Math.min(1f, lo));
                hi = Math.max(lo, Math.min(1f, hi));
                float sl = barLeft + (barRight - barLeft) * lo;
                float sr = barLeft + (barRight - barLeft) * hi;
                if (sr - sl < barH) sr = Math.min(barRight, sl + barH);
                seg.set(sl, cy - barH / 2f, sr, cy + barH / 2f);
                barPaint.setShader(barShader);
                canvas.drawRoundRect(seg, barH / 2f, barH / 2f, barPaint);
                barPaint.setShader(null);
            }
            if (isToday && !Double.isNaN(currentTemp)) {
                float frac = (float) ((Units.tempValue(currentTemp, unit) - globalMin) / (globalMax - globalMin));
                frac = Math.max(0f, Math.min(1f, frac));
                float mcx = barLeft + (barRight - barLeft) * frac;
                markerPaint.setColor(0x66000000);
                canvas.drawCircle(mcx, cy, Ui.dp(getContext(), 4.6f), markerPaint);
                markerPaint.setColor(Color.WHITE);
                canvas.drawCircle(mcx, cy, Ui.dp(getContext(), 2.8f), markerPaint);
            }

            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setTextSize(sp(13));
            textPaint.setColor(Ui.TEXT_2);
            textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            canvas.drawText(Units.tempText(d.temperatureMin, unit), xTemp, cy + Ui.dp(getContext(), 4.5f), textPaint);
            textPaint.setTextAlign(Paint.Align.RIGHT);
            textPaint.setColor(Ui.TEXT);
            textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            canvas.drawText(Units.tempText(d.temperatureMax, unit), w - padX, cy + Ui.dp(getContext(), 4.5f), textPaint);

            if (i < count - 1) {
                linePaint.setColor(0x12FFFFFF);
                canvas.drawRect(xDay, top + rowH - Math.max(1, Ui.dp(getContext(), 0.6f)), w - padX, top + rowH, linePaint);
            }
        }
        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    private static String ellipsize(Paint p, String s, float maxW) {
        if (s == null) return "";
        if (p.measureText(s) <= maxW) return s;
        for (int len = s.length() - 1; len > 0; len--) {
            String t = s.substring(0, len) + "…";
            if (p.measureText(t) <= maxW) return t;
        }
        return "…";
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX(); downY = event.getY();
                downIndex = hasData ? (int) (event.getY() / Ui.dp(getContext(), 54)) : -1;
                return true;
            case MotionEvent.ACTION_UP:
                boolean tap = Math.abs(event.getX() - downX) < touchSlop && Math.abs(event.getY() - downY) < touchSlop;
                if (tap) {
                    performClick();
                    int idx = downIndex;
                    if (idx >= 0 && idx < Math.min(showCount, days.size()) && listener != null) {
                        listener.onDayClick(idx, days.get(idx));
                    }
                }
                downIndex = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                downIndex = -1;
                return false;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }
}
