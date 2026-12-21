package com.deliciousdiamond.tianqing;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Vector weather pictograms drawn directly with Canvas (no bitmap assets, sharp at every density). */
public final class WeatherGlyph {
    private WeatherGlyph() {}

    public static final int SUN = 0xFFFFD66B;
    public static final int SUN_RAY = 0xFFFFE08D;
    public static final int MOON = 0xFFEEF2FF;
    public static final int CLOUD = 0xFFF2F8FE;
    public static final int CLOUD_SHADE = 0xFFB7CBDF;
    public static final int RAIN = 0xFF8AD8FF;
    public static final int SNOW = 0xFFEAF6FF;
    public static final int BOLT = 0xFFFFDC5E;
    public static final int FOG = 0xFFC7DBEC;

    public static void draw(Canvas c, int code, boolean isDay, float cx, float cy, float size) {
        float S = size;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);

        switch (code) {
            case 0:
                if (isDay) sun(c, p, cx, cy, S * 0.21f);
                else moon(c, p, cx - S * 0.015f, cy, S * 0.31f);
                break;
            case 1:
            case 2: {
                float big = code == 2 ? 0.75f : 0.70f;
                if (isDay) sun(c, p, cx - S * 0.17f, cy - S * 0.17f, S * 0.155f);
                else moon(c, p, cx - S * 0.18f, cy - S * 0.17f, S * (code == 2 ? 0.165f : 0.20f));
                cloud(c, p, cx + S * 0.05f, cy + S * 0.14f, S * big);
                break;
            }
            case 3:
                cloud(c, p, cx - S * 0.025f, cy - S * 0.16f, S * 0.63f, 0xFFAFC4D9);
                cloud(c, p, cx + S * 0.045f, cy + S * 0.11f, S * 0.78f, CLOUD);
                break;
            case 45:
            case 48: {
                cloud(c, p, cx, cy - S * 0.14f, S * 0.70f);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(FOG);
                p.setStrokeWidth(S * 0.062f);
                c.drawLine(cx - S * 0.34f, cy + S * 0.20f, cx + S * 0.30f, cy + S * 0.20f, p);
                c.drawLine(cx - S * 0.16f, cy + S * 0.31f, cx + S * 0.36f, cy + S * 0.31f, p);
                c.drawLine(cx - S * 0.32f, cy + S * 0.42f, cx + S * 0.18f, cy + S * 0.42f, p);
                if (code == 48) {
                    snowflake(c, p, cx + S * 0.34f, cy - S * 0.29f, S * 0.075f, SNOW);
                    snowflake(c, p, cx - S * 0.30f, cy - S * 0.31f, S * 0.055f, SNOW);
                }
                break;
            }
            case 51: case 53: case 55: case 56: case 57: {
                cloud(c, p, cx, cy - S * 0.16f, S * 0.82f);
                drops(c, p, cx, cy, S, code == 55 || code == 57 ? 4 : 3, code == 55 ? S * 0.15f : S * 0.11f, code == 55 || code == 57);
                if (code == 56 || code == 57) snowflake(c, p, cx + S * 0.23f, cy + S * 0.38f, S * 0.075f, SNOW);
                break;
            }
            case 61: case 63: case 65: case 66: case 67:
            case 80: case 81: case 82: {
                cloud(c, p, cx, cy - S * 0.16f, S * 0.82f);
                boolean heavy = code == 65 || code == 67 || code == 82;
                int n = heavy ? 5 : (code == 63 || code == 81 ? 4 : 3);
                drops(c, p, cx, cy, S, n, heavy ? S * 0.24f : (code == 63 || code == 81 ? S * 0.19f : S * 0.15f), heavy || code == 63 || code == 81);
                if (code == 66 || code == 67) snowflake(c, p, cx + S * 0.27f, cy + S * 0.38f, S * 0.07f, SNOW);
                break;
            }
            case 71: case 73: case 75: case 77: case 85: case 86: {
                cloud(c, p, cx, cy - S * 0.16f, S * 0.82f);
                boolean many = code == 73 || code == 75 || code == 85 || code == 86;
                snowflake(c, p, cx - S * 0.23f, cy + S * 0.27f, S * 0.075f, SNOW);
                snowflake(c, p, cx + S * 0.23f, cy + S * 0.27f, S * 0.075f, SNOW);
                if (many) snowflake(c, p, cx, cy + S * 0.39f, S * 0.07f, SNOW);
                if (code == 75 || code == 86) {
                    snowflake(c, p, cx - S * 0.04f, cy + S * 0.49f, S * 0.05f, SNOW);
                }
                break;
            }
            case 95: case 96: case 99: {
                cloud(c, p, cx, cy - S * 0.18f, S * 0.82f);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(RAIN);
                p.setStrokeWidth(S * 0.043f);
                c.drawLine(cx - S * 0.31f, cy + S * 0.14f, cx - S * 0.35f, cy + S * 0.32f, p);
                c.drawLine(cx + S * 0.30f, cy + S * 0.14f, cx + S * 0.26f, cy + S * 0.32f, p);
                if (code != 95) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(SNOW);
                    c.drawCircle(cx - S * 0.26f, cy + S * 0.40f, S * 0.04f, p);
                    c.drawCircle(cx + S * 0.25f, cy + S * 0.39f, S * 0.03f, p);
                }
                Path bolt = new Path();
                bolt.moveTo(cx + S * 0.04f, cy + S * 0.06f);
                bolt.lineTo(cx - S * 0.15f, cy + S * 0.29f);
                bolt.lineTo(cx - S * 0.02f, cy + S * 0.29f);
                bolt.lineTo(cx - S * 0.10f, cy + S * 0.49f);
                bolt.lineTo(cx + S * 0.16f, cy + S * 0.20f);
                bolt.lineTo(cx + S * 0.03f, cy + S * 0.20f);
                bolt.lineTo(cx + S * 0.15f, cy + S * 0.06f);
                bolt.close();
                p.setStyle(Paint.Style.FILL);
                p.setColor(BOLT);
                c.drawPath(bolt, p);
                break;
            }
            default:
                if (isDay) sun(c, p, cx, cy, S * 0.21f);
                else moon(c, p, cx, cy, S * 0.31f);
                break;
        }
    }

    private static void sun(Canvas c, Paint p, float cx, float cy, float r) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(20, 255, 220, 130));
        c.drawCircle(cx, cy, r * 2.05f, p);
        p.setColor(Color.argb(26, 255, 226, 145));
        c.drawCircle(cx, cy, r * 1.65f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(SUN_RAY);
        p.setStrokeWidth(Math.max(1.5f, r * 0.20f));
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0 + Math.PI / 8.0;
            float r1 = r * 1.45f, r2 = r * 1.88f;
            c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                    cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(SUN);
        c.drawCircle(cx, cy, r, p);
        p.setColor(0x33FFFFFF);
        c.drawCircle(cx - r * 0.30f, cy - r * 0.32f, r * 0.30f, p);
    }

    private static void moon(Canvas c, Paint p, float cx, float cy, float r) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(16, 226, 236, 255));
        c.drawCircle(cx, cy, r * 1.55f, p);
        Path a = new Path();
        a.addCircle(cx, cy, r, Path.Direction.CW);
        Path b = new Path();
        b.addCircle(cx + r * 0.44f, cy - r * 0.18f, r * 0.88f, Path.Direction.CW);
        Path crescent = new Path();
        crescent.op(a, b, Path.Op.DIFFERENCE);
        p.setColor(MOON);
        c.drawPath(crescent, p);
        p.setColor(0xFFDCE7FF);
        c.drawCircle(cx + r * 0.95f, cy - r * 0.80f, r * 0.085f, p);
        c.drawCircle(cx + r * 0.62f, cy - r * 1.12f, r * 0.055f, p);
        c.drawCircle(cx + r * 1.20f, cy - r * 0.33f, r * 0.045f, p);
    }

    private static void cloud(Canvas c, Paint p, float cx, float cy, float w) {
        cloud(c, p, cx, cy, w, CLOUD);
    }

    private static void cloud(Canvas c, Paint p, float cx, float cy, float w, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x4407142A);
        cloudShape(c, p, cx + w * 0.035f, cy + w * 0.055f, w);
        p.setColor(CLOUD_SHADE);
        cloudShape(c, p, cx + w * 0.012f, cy + w * 0.022f, w);
        p.setColor(color);
        cloudShape(c, p, cx, cy, w);
        // soft highlight
        p.setColor(0x33FFFFFF);
        c.drawCircle(cx - w * 0.055f, cy - w * 0.13f, w * 0.145f, p);
    }

    private static void cloudShape(Canvas c, Paint p, float cx, float cy, float w) {
        float left = cx - w * 0.44f, right = cx + w * 0.44f;
        float top = cy + w * 0.02f, bottom = cy + w * 0.27f;
        RectF base = new RectF(left, top, right, bottom);
        c.drawRoundRect(base, w * 0.125f, w * 0.125f, p);
        c.drawCircle(cx - w * 0.25f, cy + w * 0.06f, w * 0.185f, p);
        c.drawCircle(cx - w * 0.015f, cy - w * 0.10f, w * 0.245f, p);
        c.drawCircle(cx + w * 0.225f, cy + w * 0.045f, w * 0.165f, p);
    }

    private static void drops(Canvas c, Paint p, float cx, float cy, float S, int count, float length, boolean strong) {
        p.setStyle(Paint.Style.STROKE);
        p.setColor(RAIN);
        p.setStrokeWidth(strong ? S * 0.050f : S * 0.043f);
        float[] xs = {-0.24f, 0f, 0.24f, -0.12f, 0.12f};
        for (int i = 0; i < count && i < xs.length; i++) {
            float x = cx + S * xs[i];
            float y0 = cy + S * (i % 2 == 0 ? 0.20f : 0.18f);
            c.drawLine(x, y0, x - S * 0.035f, y0 + length, p);
        }
    }

    private static void snowflake(Canvas c, Paint p, float cx, float cy, float r, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setColor(color);
        p.setStrokeWidth(Math.max(1.2f, r * 0.24f));
        for (int i = 0; i < 3; i++) {
            double a = i * Math.PI / 3.0;
            float dx = (float) Math.cos(a) * r, dy = (float) Math.sin(a) * r;
            c.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, p);
        }
    }
}
