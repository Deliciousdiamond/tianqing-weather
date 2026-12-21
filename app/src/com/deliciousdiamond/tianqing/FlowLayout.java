package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/** Simple wrapping ViewGroup used by the popular-city chip cloud. */
public final class FlowLayout extends ViewGroup {
    private final int hSpace;
    private final int vSpace;

    public FlowLayout(Context c) {
        this(c, null);
    }

    public FlowLayout(Context c, AttributeSet attrs) {
        super(c, attrs);
        hSpace = Ui.dp(c, 8);
        vSpace = Ui.dp(c, 8);
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int maxW = widthMode == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : widthSize - getPaddingLeft() - getPaddingRight();
        int lineW = 0, lineH = 0, totalH = 0, maxLineW = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            measureChild(child, MeasureSpec.makeMeasureSpec(Math.max(0, maxW), MeasureSpec.AT_MOST), heightMeasureSpec);
            int cw = child.getMeasuredWidth(), ch = child.getMeasuredHeight();
            if (lineW > 0 && lineW + hSpace + cw > maxW) {
                maxLineW = Math.max(maxLineW, lineW);
                totalH += lineH + vSpace;
                lineW = cw;
                lineH = ch;
            } else {
                if (lineW > 0) lineW += hSpace;
                lineW += cw;
                lineH = Math.max(lineH, ch);
            }
        }
        maxLineW = Math.max(maxLineW, lineW);
        totalH += lineH;
        int width = widthMode == MeasureSpec.EXACTLY ? widthSize : Math.min(maxLineW + getPaddingLeft() + getPaddingRight(), widthSize);
        int height = resolveSize(totalH + getPaddingTop() + getPaddingBottom(), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int maxW = r - l - getPaddingRight();
        int x = getPaddingLeft();
        int y = getPaddingTop();
        int lineH = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            int cw = child.getMeasuredWidth(), ch = child.getMeasuredHeight();
            if (x > getPaddingLeft() && x + cw > maxW) {
                x = getPaddingLeft();
                y += lineH + vSpace;
                lineH = 0;
            }
            child.layout(x, y, x + cw, y + ch);
            x += cw + hSpace;
            lineH = Math.max(lineH, ch);
        }
    }
}
