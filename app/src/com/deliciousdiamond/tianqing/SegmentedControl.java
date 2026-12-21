package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Pill-shaped grouped single-choice control with an animated-looking tonal selection. */
public final class SegmentedControl extends LinearLayout {
    public interface OnSelectListener { void onSelect(int index); }

    private TextView[] items = new TextView[0];
    private int selected = 0;
    private OnSelectListener listener;

    public SegmentedControl(Context c) {
        super(c);
        setOrientation(HORIZONTAL);
        setPadding(Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4));
        setBackground(Ui.stroke(c, 0x14FFFFFF, Ui.OUTLINE, 999, 1));
        setClipToOutline(true);
    }

    public void setOnSelectListener(OnSelectListener l) { listener = l; }

    public void setOptions(String[] options, int initial) {
        removeAllViews();
        items = new TextView[options.length];
        selected = Math.max(0, Math.min(options.length - 1, initial));
        for (int i = 0; i < options.length; i++) {
            final int idx = i;
            TextView t = Ui.text(getContext(), options[i], 13.5f, Ui.TEXT_2, Ui.TF_MEDIUM);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setPadding(Ui.dp(getContext(), 8), Ui.dp(getContext(), 10), Ui.dp(getContext(), 8), Ui.dp(getContext(), 10));
            t.setClickable(true);
            t.setFocusable(true);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { select(idx, true); }
            });
            LayoutParams lp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            t.setLayoutParams(lp);
            items[i] = t;
            addView(t);
        }
        refresh();
    }

    public void select(int index, boolean notify) {
        if (index < 0 || index >= items.length) return;
        if (selected == index) { refresh(); return; }
        selected = index;
        refresh();
        if (notify && listener != null) listener.onSelect(selected);
    }

    public int getSelected() { return selected; }

    public void setSelected(int index) { select(index, false); }

    private void refresh() {
        for (int i = 0; i < items.length; i++) {
            TextView t = items[i];
            boolean on = i == selected;
            t.setTextColor(on ? Ui.ON_PRIMARY_CONTAINER : Ui.TEXT_2);
            t.setTypeface(android.graphics.Typeface.create(on ? "sans-serif-medium" : "sans-serif", android.graphics.Typeface.NORMAL));
            if (on) {
                t.setBackground(Ui.rippleRound(Ui.round(getContext(), Ui.PRIMARY_CONTAINER, 999), 0x44CDE8FF, getContext(), 999));
            } else {
                t.setBackground(Ui.rippleRound(Ui.round(getContext(), Color.TRANSPARENT, 999), 0x33FFFFFF, getContext(), 999));
            }
        }
    }
}
