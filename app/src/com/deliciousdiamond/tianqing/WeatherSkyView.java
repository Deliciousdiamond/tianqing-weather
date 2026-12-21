package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * Animated weather backdrop: layered sky gradients, soft glows, drifting clouds, twinkling stars,
 * rain, snow and distant lightning. Pure Canvas, no images or external animation libraries.
 */
public final class WeatherSkyView extends View {
    private int scene = WeatherCodes.SCENE_CLEAR_NIGHT;
    private boolean animated = true;
    private boolean running;
    private boolean powerSave;
    private float t;
    private long lastTick;
    private long lastInvalidate;

    private final Paint bgPaint = new Paint();
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cloudPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flashPaint = new Paint();
    private final Paint darkPaint = new Paint();

    private int[] sky;
    private int glowColor;
    private float glowX = 0.82f, glowY = 0.11f;

    private static final int MAX_CLOUDS = 7;
    private final int cloudCount = MAX_CLOUDS;
    private final float[] cloudX = new float[MAX_CLOUDS];
    private final float[] cloudY = new float[MAX_CLOUDS];
    private final float[] cloudW = new float[MAX_CLOUDS];
    private final float[] cloudSpeed = new float[MAX_CLOUDS];
    private final float[] cloudAlpha = new float[MAX_CLOUDS];

    private static final int MAX_STARS = 46;
    private final int starCount = MAX_STARS;
    private final float[] starX = new float[MAX_STARS];
    private final float[] starY = new float[MAX_STARS];
    private final float[] starR = new float[MAX_STARS];
    private final float[] starPhase = new float[MAX_STARS];
    private final float[] starAlpha = new float[MAX_STARS];

    private static final int MAX_RAIN = 100;
    private final int rainCount = MAX_RAIN;
    private final float[] rainX = new float[MAX_RAIN];
    private final float[] rainY = new float[MAX_RAIN];
    private final float[] rainLen = new float[MAX_RAIN];
    private final float[] rainSpeed = new float[MAX_RAIN];
    private final float[] rainAlpha = new float[MAX_RAIN];

    private static final int MAX_SNOW = 80;
    private final int snowCount = MAX_SNOW;
    private final float[] snowX = new float[MAX_SNOW];
    private final float[] snowY = new float[MAX_SNOW];
    private final float[] snowR = new float[MAX_SNOW];
    private final float[] snowSpeed = new float[MAX_SNOW];
    private final float[] snowPhase = new float[MAX_SNOW];
    private final float[] snowAlpha = new float[MAX_SNOW];

    private final RectF rect = new RectF();
    private final Path moonCut = new Path();
    private final Path moonPath = new Path();
    private final Path moonBase = new Path();

    private final Runnable frame = new Runnable() {
        @Override public void run() {
            if (!running) return;
            long now = SystemClock.uptimeMillis();
            t = (now - lastTick) / 1000f + t;
            lastTick = now;
            if (now - lastInvalidate >= 32) {
                lastInvalidate = now;
                invalidate();
            }
            postOnAnimation(this);
        }
    };

    public WeatherSkyView(Context c) {
        super(c);
        init(c);
    }

    public WeatherSkyView(Context c, AttributeSet attrs) {
        super(c, attrs);
        init(c);
    }

    private void init(Context c) {
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        powerSave = false;
        Random r = new Random(20261221L);
        for (int i = 0; i < cloudCount; i++) {
            cloudX[i] = r.nextFloat() * 1.5f - 0.25f;
            cloudY[i] = 0.02f + r.nextFloat() * 0.72f;
            cloudW[i] = 0.32f + r.nextFloat() * 0.34f;
            cloudSpeed[i] = 0.003f + r.nextFloat() * 0.006f;
            cloudAlpha[i] = 0.035f + r.nextFloat() * 0.075f;
        }
        for (int i = 0; i < starCount; i++) {
            starX[i] = r.nextFloat();
            starY[i] = r.nextFloat() * 0.72f;
            starR[i] = 1.0f + r.nextFloat() * 1.6f;
            starPhase[i] = r.nextFloat() * 6.28f;
            starAlpha[i] = 0.25f + r.nextFloat() * 0.6f;
        }
        for (int i = 0; i < rainCount; i++) {
            rainX[i] = r.nextFloat();
            rainY[i] = r.nextFloat();
            rainLen[i] = 0.018f + r.nextFloat() * 0.032f;
            rainSpeed[i] = 0.55f + r.nextFloat() * 0.85f;
            rainAlpha[i] = 0.10f + r.nextFloat() * 0.25f;
        }
        for (int i = 0; i < snowCount; i++) {
            snowX[i] = r.nextFloat();
            snowY[i] = r.nextFloat();
            snowR[i] = 1.2f + r.nextFloat() * 2.8f;
            snowSpeed[i] = 0.035f + r.nextFloat() * 0.09f;
            snowPhase[i] = r.nextFloat() * 6.28f;
            snowAlpha[i] = 0.18f + r.nextFloat() * 0.46f;
        }
        applyScene();
    }

    public void configure(int newScene) {
        if (newScene == scene) return;
        scene = newScene;
        applyScene();
        invalidate();
    }

    public void setAnimated(boolean enabled) {
        if (animated == enabled) return;
        animated = enabled;
        if (enabled) startLoop(); else stopLoop();
        invalidate();
    }

    private void applyScene() {
        switch (scene) {
            case WeatherCodes.SCENE_CLEAR_DAY:
                sky = new int[]{0xFF103C6D, 0xFF0B2548, 0xFF07111F}; glowColor = 0x66FFD580; glowX = 0.82f; glowY = 0.10f; break;
            case WeatherCodes.SCENE_CLEAR_NIGHT:
                sky = new int[]{0xFF050A17, 0xFF0B1730, 0xFF070D1B}; glowColor = 0x339FC7FF; glowX = 0.80f; glowY = 0.10f; break;
            case WeatherCodes.SCENE_PARTLY_DAY:
                sky = new int[]{0xFF123B67, 0xFF0C2745, 0xFF081421}; glowColor = 0x4DFFD580; glowX = 0.80f; glowY = 0.11f; break;
            case WeatherCodes.SCENE_PARTLY_NIGHT:
                sky = new int[]{0xFF071122, 0xFF0D1A31, 0xFF080F1C}; glowColor = 0x269FC7FF; glowX = 0.80f; glowY = 0.11f; break;
            case WeatherCodes.SCENE_CLOUDY_DAY:
                sky = new int[]{0xFF20364F, 0xFF142338, 0xFF0A121E}; glowColor = 0x2E9FC4E8; glowX = 0.72f; glowY = 0.09f; break;
            case WeatherCodes.SCENE_CLOUDY_NIGHT:
                sky = new int[]{0xFF0E1726, 0xFF0B131F, 0xFF070C14}; glowColor = 0x1F8FB3DC; glowX = 0.74f; glowY = 0.09f; break;
            case WeatherCodes.SCENE_OVERCAST:
                sky = new int[]{0xFF1C2A3B, 0xFF131E2C, 0xFF0A111A}; glowColor = 0x1D9DB7C9; glowX = 0.70f; glowY = 0.10f; break;
            case WeatherCodes.SCENE_FOG:
                sky = new int[]{0xFF263544, 0xFF182430, 0xFF0D151E}; glowColor = 0x22B6C9D8; glowX = 0.6f; glowY = 0.25f; break;
            case WeatherCodes.SCENE_RAIN:
                sky = new int[]{0xFF11283A, 0xFF0B1B2B, 0xFF060F19}; glowColor = 0x225AAED6; glowX = 0.72f; glowY = 0.10f; break;
            case WeatherCodes.SCENE_SNOW:
                sky = new int[]{0xFF1E3853, 0xFF13263C, 0xFF0B1624}; glowColor = 0x2CA7D8FF; glowX = 0.75f; glowY = 0.10f; break;
            case WeatherCodes.SCENE_THUNDER:
                sky = new int[]{0xFF101728, 0xFF0A0F1C, 0xFF050810}; glowColor = 0x246C7BFF; glowX = 0.74f; glowY = 0.10f; break;
            default:
                sky = new int[]{0xFF0E1B30, 0xFF0B1729, 0xFF070D18}; glowColor = 0x269FC7FF; break;
        }
        updateShaders();
    }

    private void updateShaders() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0 || sky == null) return;
        bgPaint.setShader(new LinearGradient(0, 0, 0, h, sky, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        glowPaint.setShader(new RadialGradient(w * glowX, h * glowY, Math.max(w, h) * 0.62f,
                new int[]{glowColor, glowColor & 0x00FFFFFF}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        darkPaint.setShader(new LinearGradient(0, h * 0.62f, 0, h,
                new int[]{0x00000000, 0x59060B12}, null, Shader.TileMode.CLAMP));
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateShaders();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        lastTick = SystemClock.uptimeMillis();
        startLoop();
    }

    @Override protected void onDetachedFromWindow() {
        stopLoop();
        super.onDetachedFromWindow();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) {
            lastTick = SystemClock.uptimeMillis();
            startLoop();
        } else {
            stopLoop();
        }
    }

    @Override public void setVisibility(int visibility) {
        super.setVisibility(visibility);
        if (visibility == VISIBLE) startLoop(); else stopLoop();
    }

    private void startLoop() {
        if (!animated || running) return;
        running = true;
        lastTick = SystemClock.uptimeMillis();
        lastInvalidate = 0;
        postOnAnimation(frame);
    }

    private void stopLoop() {
        running = false;
        removeCallbacks(frame);
    }

    private boolean cloudsActive() {
        return scene != WeatherCodes.SCENE_CLEAR_DAY && scene != WeatherCodes.SCENE_CLEAR_NIGHT;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        float time = animated ? t : 14f;
        canvas.drawRect(0, 0, w, h, bgPaint);
        canvas.drawRect(0, 0, w, h, glowPaint);

        // Stars in night scenes.
        if (scene == WeatherCodes.SCENE_CLEAR_NIGHT || scene == WeatherCodes.SCENE_PARTLY_NIGHT) {
            int n = scene == WeatherCodes.SCENE_CLEAR_NIGHT ? starCount : starCount / 2;
            for (int i = 0; i < n; i++) {
                float tw = 0.62f + 0.38f * (float) Math.sin(time * 0.65f + starPhase[i]);
                starPaint.setColor(Color.argb((int) (255 * starAlpha[i] * tw), 222, 234, 255));
                canvas.drawCircle(starX[i] * w, starY[i] * h, Ui.dp(getContext(), starR[i]) * 0.5f, starPaint);
            }
        }

        drawCelestial(canvas, w, h);

        // Drifting clouds.
        if (cloudsActive()) {
            int count = 4;
            float boost = 1f;
            switch (scene) {
                case WeatherCodes.SCENE_PARTLY_DAY:
                case WeatherCodes.SCENE_PARTLY_NIGHT: count = 4; boost = 0.9f; break;
                case WeatherCodes.SCENE_CLOUDY_DAY:
                case WeatherCodes.SCENE_CLOUDY_NIGHT: count = 5; boost = 1.15f; break;
                case WeatherCodes.SCENE_OVERCAST: count = 6; boost = 1.35f; break;
                case WeatherCodes.SCENE_RAIN:
                case WeatherCodes.SCENE_THUNDER: count = 6; boost = 1.25f; break;
                case WeatherCodes.SCENE_SNOW: count = 5; boost = 1.0f; break;
                case WeatherCodes.SCENE_FOG: count = 4; boost = 0.95f; break;
                default: break;
            }
            for (int i = 0; i < count; i++) {
                float x = ((cloudX[i] + time * cloudSpeed[i] + 0.3f) % 1.7f - 0.25f) * w;
                float y = cloudY[i] * h;
                float cw = cloudW[i] * w;
                float a = Math.min(0.20f, cloudAlpha[i] * boost);
                cloudPaint.setColor(Color.argb((int) (a * 255), 234, 242, 252));
                drawCloud(canvas, x, y, cw, cloudPaint);
            }
        }

        // Fog bands.
        if (scene == WeatherCodes.SCENE_FOG) {
            for (int i = 0; i < 4; i++) {
                float yy = h * (0.36f + i * 0.11f) + (float) Math.sin(time * 0.22f + i) * h * 0.012f;
                cloudPaint.setColor(Color.argb(15 + i * 3, 205, 220, 234));
                rect.set(-w * 0.1f + i * w * 0.04f, yy, w * 1.1f - i * w * 0.05f, yy + h * 0.055f);
                canvas.drawRoundRect(rect, h * 0.03f, h * 0.03f, cloudPaint);
            }
        }

        // Rain.
        if (scene == WeatherCodes.SCENE_RAIN || scene == WeatherCodes.SCENE_THUNDER) {
            particlePaint.setStyle(Paint.Style.STROKE);
            particlePaint.setStrokeCap(Paint.Cap.ROUND);
            particlePaint.setStrokeWidth(Math.max(Ui.dp(getContext(), 1f), w * 0.0026f));
            int n = scene == WeatherCodes.SCENE_THUNDER ? rainCount : rainCount - 12;
            for (int i = 0; i < n; i++) {
                float yy = (rainY[i] + time * rainSpeed[i]) % 1.1f;
                float y = (yy - 0.05f) * (h * 1.08f);
                float x = rainX[i] * w + yy * w * 0.035f;
                float len = rainLen[i] * h;
                particlePaint.setColor(Color.argb((int) (rainAlpha[i] * 255), 150, 216, 255));
                canvas.drawLine(x, y, x - len * 0.24f, y + len, particlePaint);
            }
        }

        // Snow.
        if (scene == WeatherCodes.SCENE_SNOW) {
            particlePaint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < snowCount; i++) {
                float yy = (snowY[i] + time * snowSpeed[i]) % 1.1f;
                float x = snowX[i] * w + (float) Math.sin(time * 0.55f + snowPhase[i]) * w * 0.018f;
                particlePaint.setColor(Color.argb((int) (snowAlpha[i] * 255), 238, 247, 255));
                canvas.drawCircle(x, (yy - 0.05f) * h * 1.1f, Ui.dp(getContext(), snowR[i]) * 0.55f, particlePaint);
            }
        }

        // Thunder flash.
        if (scene == WeatherCodes.SCENE_THUNDER) {
            float cycle = time % 8.3f;
            float a = 0;
            if (cycle < 0.09f) a = (1 - cycle / 0.09f) * 0.10f;
            else if (cycle > 0.18f && cycle < 0.26f) a = (1 - (cycle - 0.18f) / 0.08f) * 0.06f;
            if (a > 0) {
                flashPaint.setColor(Color.argb((int) (a * 255), 226, 236, 255));
                canvas.drawRect(0, 0, w, h, flashPaint);
            }
        }

        canvas.drawRect(0, 0, w, h, darkPaint);
    }

    private void drawCelestial(Canvas canvas, int w, int h) {
        boolean sun = scene == WeatherCodes.SCENE_CLEAR_DAY || scene == WeatherCodes.SCENE_PARTLY_DAY;
        boolean moon = scene == WeatherCodes.SCENE_CLEAR_NIGHT || scene == WeatherCodes.SCENE_PARTLY_NIGHT;
        if (!sun && !moon) return;
        float cx = w * 0.825f, cy = h * 0.095f;
        float r = Math.min(w, h) * 0.052f;
        if (sun) {
            particlePaint.setStyle(Paint.Style.STROKE);
            particlePaint.setStrokeCap(Paint.Cap.ROUND);
            particlePaint.setColor(Color.argb(58, 255, 224, 150));
            particlePaint.setStrokeWidth(r * 0.18f);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + Math.PI / 8;
                canvas.drawLine(cx + (float) Math.cos(a) * r * 1.45f, cy + (float) Math.sin(a) * r * 1.45f,
                        cx + (float) Math.cos(a) * r * 1.9f, cy + (float) Math.sin(a) * r * 1.9f, particlePaint);
            }
            particlePaint.setStyle(Paint.Style.FILL);
            particlePaint.setColor(Color.argb((int) (scene == WeatherCodes.SCENE_CLEAR_DAY ? 120 : 65), 255, 216, 125));
            canvas.drawCircle(cx, cy, r, particlePaint);
        } else {
            particlePaint.setColor(Color.argb(90, 225, 235, 255));
            moonBase.reset();
            moonBase.addCircle(cx, cy, r, Path.Direction.CW);
            moonCut.reset();
            moonCut.addCircle(cx + r * 0.44f, cy - r * 0.18f, r * 0.88f, Path.Direction.CW);
            moonPath.reset();
            moonPath.op(moonBase, moonCut, Path.Op.DIFFERENCE);
            canvas.drawPath(moonPath, particlePaint);
        }
    }

    private void drawCloud(Canvas canvas, float cx, float cy, float w, Paint p) {
        float left = cx - w * 0.44f;
        rect.set(left, cy + w * 0.02f, cx + w * 0.44f, cy + w * 0.27f);
        canvas.drawRoundRect(rect, w * 0.125f, w * 0.125f, p);
        canvas.drawCircle(cx - w * 0.25f, cy + w * 0.06f, w * 0.185f, p);
        canvas.drawCircle(cx - w * 0.015f, cy - w * 0.10f, w * 0.245f, p);
        canvas.drawCircle(cx + w * 0.225f, cy + w * 0.045f, w * 0.165f, p);
    }
}
