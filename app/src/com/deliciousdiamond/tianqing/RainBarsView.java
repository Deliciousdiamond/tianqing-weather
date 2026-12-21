package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Compact 3-hour, 15-minute precipitation bar chart. */
public final class RainBarsView extends View {
    private List<Model.Minute> data = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public RainBarsView(Context c) {
        super(c);
        barPaint.setStyle(Paint.Style.FILL);
        basePaint.setStyle(Paint.Style.FILL);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        textPaint.setTextAlign(Paint.Align.CENTER);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }

    public void setData(List<Model.Minute> minutes) {
        data = minutes == null ? new ArrayList<Model.Minute>() : new ArrayList<>(minutes);
        invalidate();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = resolveSize(Ui.dp(getContext(), 280), widthMeasureSpec);
        int h = resolveSize(Ui.dp(getContext(), 74), heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0 || data.isEmpty()) return;
        float top = Ui.dp(getContext(), 6);
        float bottom = h - Ui.dp(getContext(), 22);
        float areaH = bottom - top;
        int n = data.size();
        float colW = w / (float) n;
        float barW = colW * 0.46f;
        float max = 0.5f;
        for (Model.Minute m : data) if (m.precipitation > max) max = (float) m.precipitation;

        // faint baseline
        basePaint.setColor(0x1FFFFFFF);
        rect.set(0, bottom - Ui.dp(getContext(), 2), w, bottom);
        canvas.drawRoundRect(rect, Ui.dp(getContext(), 2), Ui.dp(getContext(), 2), basePaint);

        for (int i = 0; i < n; i++) {
            float mm = (float) data.get(i).precipitation;
            if (mm <= 0) {
                barPaint.setColor(0x1FFFFFFF);
                float cx = i * colW + colW / 2f;
                rect.set(cx - barW / 2f, bottom - Ui.dp(getContext(), 2.5f), cx + barW / 2f, bottom);
                canvas.drawRoundRect(rect, barW / 2f, barW / 2f, barPaint);
                continue;
            }
            float bh = Math.max(Ui.dp(getContext(), 3.5f), mm / max * areaH);
            float cx = i * colW + colW / 2f;
            barPaint.setColor(i == 0 ? 0xFF9FE0FF : 0xB38AD8FF);
            rect.set(cx - barW / 2f, bottom - bh, cx + barW / 2f, bottom);
            canvas.drawRoundRect(rect, barW / 2f, barW / 2f, barPaint);
        }

        textPaint.setColor(Ui.TEXT_3);
        textPaint.setTextSize(sp(10f));
        float baseline = h - Ui.dp(getContext(), 6);
        if (n >= 3) {
            textPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText("现在", 0, baseline, textPaint);
            textPaint.setTextAlign(Paint.Align.CENTER);
            if (n >= 9) {
                canvas.drawText("1 小时后", 4 * colW + colW / 2f, baseline, textPaint);
                canvas.drawText("2 小时后", 8 * colW + colW / 2f, baseline, textPaint);
            } else {
                canvas.drawText("稍后", w / 2f, baseline, textPaint);
            }
            textPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText("3 小时", w, baseline, textPaint);
        }
    }
}
