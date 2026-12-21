package com.deliciousdiamond.tianqing;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.DecelerateInterpolator;

/** A compact Material-style switch with animated thumb size and track colour. */
public final class M3SwitchView extends View {
    public interface OnCheckedChangeListener { void onCheckedChanged(boolean checked); }

    private boolean checked;
    private float progress;
    private ValueAnimator animator;
    private OnCheckedChangeListener listener;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public M3SwitchView(Context c) {
        super(c);
        setClickable(true);
        setFocusable(true);
        strokePaint.setStyle(Paint.Style.STROKE);
    }

    public boolean isChecked() { return checked; }

    public void setOnCheckedChangeListener(OnCheckedChangeListener l) { listener = l; }

    public void setChecked(boolean value, boolean animate) {
        boolean changed = checked != value;
        checked = value;
        if (animator != null) animator.cancel();
        float target = value ? 1f : 0f;
        if (!animate || !changed) {
            progress = target;
            invalidate();
        } else {
            animator = ValueAnimator.ofFloat(progress, target);
            animator.setDuration(180);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator animation) {
                    progress = (float) animation.getAnimatedValue();
                    invalidate();
                }
            });
            animator.start();
        }
    }

    public void setChecked(boolean value) { setChecked(value, true); }

    public void toggle() {
        boolean next = !checked;
        setChecked(next, true);
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_CLICKED);
        if (listener != null) listener.onCheckedChanged(next);
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = resolveSize(Ui.dp(getContext(), 56), widthMeasureSpec);
        int h = resolveSize(Ui.dp(getContext(), 40), heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        float tw = Ui.dp(getContext(), 52), th = Ui.dp(getContext(), 32);
        float left = (w - tw) / 2f, top = (h - th) / 2f;
        float p = Math.max(0f, Math.min(1f, progress));

        int trackOff = 0xFF2A3645;
        int trackOn = Ui.PRIMARY;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(blend(trackOff, trackOn, p));
        rect.set(left, top, left + tw, top + th);
        canvas.drawRoundRect(rect, th / 2f, th / 2f, paint);

        float strokeAlpha = (1f - p);
        if (strokeAlpha > 0.01f) {
            strokePaint.setColor(blend(0xFF8E99AC, 0x00A6D8FF, p));
            strokePaint.setStrokeWidth(Ui.dp(getContext(), 2));
            canvas.drawRoundRect(rect, th / 2f, th / 2f, strokePaint);
        }

        float thumbR = lerp(Ui.dp(getContext(), 8), Ui.dp(getContext(), 12), p);
        float cx = lerp(left + th / 2f, left + tw - th / 2f, p);
        float cy = top + th / 2f;
        if (p > 0.02f && p < 1f) {
            paint.setColor(0x33FFFFFF);
            canvas.drawCircle(cx, cy, thumbR + Ui.dp(getContext(), 4) * (float) Math.sin(Math.PI * p), paint);
        }
        paint.setColor(blend(0xFF8E99AC, Ui.ON_PRIMARY, p));
        canvas.drawCircle(cx, cy, thumbR, paint);
        if (p > 0.5f) {
            // subtle highlight makes the checked thumb feel more tactile
            paint.setColor(0x22FFFFFF);
            canvas.drawCircle(cx - thumbR * 0.28f, cy - thumbR * 0.3f, thumbR * 0.36f, paint);
        }
    }

    private static float lerp(float a, float b, float f) { return a + (b - a) * f; }

    private static int blend(int c1, int c2, float f) {
        float p = Math.max(0f, Math.min(1f, f));
        int a = (int) (Color.alpha(c1) + (Color.alpha(c2) - Color.alpha(c1)) * p);
        int r = (int) (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * p);
        int g = (int) (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * p);
        int b = (int) (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * p);
        return Color.argb(a, r, g, b);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            performClick();
            return true;
        }
        return event.getActionMasked() == MotionEvent.ACTION_DOWN || super.onTouchEvent(event);
    }

    @Override public boolean performClick() {
        super.performClick();
        toggle();
        return true;
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(checked);
    }
}
