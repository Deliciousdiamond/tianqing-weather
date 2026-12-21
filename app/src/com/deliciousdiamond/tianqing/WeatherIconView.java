package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** Small reusable View wrapper around WeatherGlyph. */
public final class WeatherIconView extends View {
    private int code;
    private boolean isDay = true;

    public WeatherIconView(Context c, int code, boolean isDay) {
        super(c);
        this.code = code;
        this.isDay = isDay;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setWeather(int code, boolean isDay) {
        this.code = code;
        this.isDay = isDay;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float size = Math.min(getWidth(), getHeight()) * 0.96f;
        WeatherGlyph.draw(canvas, code, isDay, cx, cy, size);
    }
}
