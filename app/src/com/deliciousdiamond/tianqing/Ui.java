package com.deliciousdiamond.tianqing;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared colours, typography and Material-style shape helpers. */
public final class Ui {
    private Ui() {}

    // Material 3 style colour roles for a dark weather surface.
    public static final int TEXT = 0xFFEAF1F8;
    public static final int TEXT_2 = 0xBDEAF1F8;
    public static final int TEXT_3 = 0x8CEAF1F8;
    public static final int PRIMARY = 0xFFA6D8FF;
    public static final int ON_PRIMARY = 0xFF00344F;
    public static final int PRIMARY_CONTAINER = 0xFF0C4A6E;
    public static final int ON_PRIMARY_CONTAINER = 0xFFCDE8FF;
    public static final int SECONDARY = 0xFF9ED6EA;
    public static final int ON_SECONDARY = 0xFF003642;
    public static final int SECONDARY_CONTAINER = 0xFF1D4F5E;
    public static final int ON_SECONDARY_CONTAINER = 0xFFBFE9F7;
    public static final int TERTIARY = 0xFFFFD36E;
    public static final int ON_TERTIARY = 0xFF3F2E00;
    public static final int TERTIARY_CONTAINER = 0xFF5B4510;
    public static final int ON_TERTIARY_CONTAINER = 0xFFFFE3A0;
    public static final int SURFACE = 0xFF101822;
    public static final int SURFACE_LOW = 0xFF141D28;
    public static final int SURFACE_HIGH = 0xFF222E3E;
    public static final int OUTLINE = 0x33FFFFFF;
    public static final int OUTLINE_SOFT = 0x1AFFFFFF;
    public static final int INNER = 0x14FFFFFF;
    public static final int INNER_STRONG = 0x22FFFFFF;
    public static final int ERROR = 0xFFFFB4AB;
    public static final int SUCCESS = 0xFF7EE2A8;
    public static final int WARN = 0xFFF5D66B;
    public static final int CARD_A = 0xEB1E2938;
    public static final int CARD_B = 0xD9161F2C;

    public static final int TF_REGULAR = 0;
    public static final int TF_MEDIUM = 1;
    public static final int TF_LIGHT = 2;
    public static final int TF_BOLD = 3;

    private static Typeface tf(int style) {
        switch (style) {
            case TF_MEDIUM: return Typeface.create("sans-serif-medium", Typeface.NORMAL);
            case TF_LIGHT: return Typeface.create("sans-serif-light", Typeface.NORMAL);
            case TF_BOLD: return Typeface.create("sans-serif", Typeface.BOLD);
            default: return Typeface.create("sans-serif", Typeface.NORMAL);
        }
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static int sp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, c.getResources().getDisplayMetrics()));
    }

    public static LinearLayout linear(Context c, int orientation) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(orientation);
        return l;
    }

    public static TextView text(Context c, CharSequence s, float sizeSp, int color, int typeface) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        t.setTextColor(color);
        t.setTypeface(tf(typeface));
        t.setIncludeFontPadding(false);
        t.setLineSpacing(sp(c, 2.5f), 1.0f);
        return t;
    }

    public static TextView number(Context c, CharSequence s, float sizeSp, int color, int typeface) {
        TextView t = text(c, s, sizeSp, color, typeface);
        t.setFontFeatureSettings("tnum");
        return t;
    }

    public static GradientDrawable round(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable stroke(Context c, int fill, int strokeColor, float radiusDp, float strokeDp) {
        GradientDrawable g = round(c, fill, radiusDp);
        g.setStroke(Math.max(1, dp(c, strokeDp)), strokeColor);
        return g;
    }

    public static GradientDrawable pill(Context c, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(c, 999));
        return g;
    }

    public static GradientDrawable pillStroke(Context c, int fill, int strokeColor) {
        GradientDrawable g = pill(c, fill);
        g.setStroke(Math.max(1, dp(c, 1)), strokeColor);
        return g;
    }

    public static GradientDrawable oval(Context c, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    public static GradientDrawable cardBackground(Context c) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{CARD_A, CARD_B});
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(c, 28));
        g.setStroke(Math.max(1, dp(c, 1)), 0x1FFFFFFF);
        return g;
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    /** A top-bar fade built from the selected solid background colour. */
    public static GradientDrawable topFade(int background) {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{withAlpha(background, 0xF0), withAlpha(background, 0xB3), withAlpha(background, 0x00)});
    }

    public static RippleDrawable ripple(Drawable content, int rippleColor) {
        ColorStateList csl = ColorStateList.valueOf(rippleColor);
        return new RippleDrawable(csl, content, null);
    }

    public static RippleDrawable rippleCircle(Drawable content, int rippleColor) {
        ColorStateList csl = ColorStateList.valueOf(rippleColor);
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(Color.WHITE);
        return new RippleDrawable(csl, content, mask);
    }

    public static RippleDrawable rippleRound(Drawable content, int rippleColor, Context c, float radiusDp) {
        ColorStateList csl = ColorStateList.valueOf(rippleColor);
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.RECTANGLE);
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(c, radiusDp));
        return new RippleDrawable(csl, content, mask);
    }

    public static LinearLayout.LayoutParams lp(Context c, int w, int h, int ldp, int tdp, int rdp, int bdp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, ldp), dp(c, tdp), dp(c, rdp), dp(c, bdp));
        return p;
    }

    public static LinearLayout.LayoutParams weight(Context c, float weight, int h, int ldp, int tdp, int rdp, int bdp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, h, weight);
        p.setMargins(dp(c, ldp), dp(c, tdp), dp(c, rdp), dp(c, bdp));
        return p;
    }

    public static LinearLayout.LayoutParams match(Context c, int tdp, int bdp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(c, tdp), 0, dp(c, bdp));
        return p;
    }

    public static View spacer(Context c, float heightDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, heightDp)));
        return v;
    }

    public static View horizontalSpacer(Context c, float widthDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, widthDp), 1));
        return v;
    }

    public static ImageButton iconButton(Context c, int resId, String description) {
        ImageButton b = new ImageButton(c);
        b.setImageResource(resId);
        b.setContentDescription(description);
        b.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        b.setPadding(dp(c, 11), dp(c, 11), dp(c, 11), dp(c, 11));
        b.setColorFilter(TEXT);
        GradientDrawable circle = oval(c, INNER);
        b.setBackground(rippleCircle(circle, 0x40FFFFFF));
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44)));
        return b;
    }

    public static TextView tonalButton(Context c, String label, View.OnClickListener click) {
        TextView b = text(c, label, 14f, ON_PRIMARY_CONTAINER, TF_MEDIUM);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 12));
        b.setBackground(rippleRound(round(c, PRIMARY_CONTAINER, 999), 0x55CDE8FF, c, 999));
        b.setClickable(true);
        b.setFocusable(true);
        if (click != null) b.setOnClickListener(click);
        return b;
    }

    public static TextView textButton(Context c, String label, int color, View.OnClickListener click) {
        TextView b = text(c, label, 14f, color, TF_MEDIUM);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
        b.setBackground(rippleRound(round(c, Color.TRANSPARENT, 999), 0x33FFFFFF, c, 999));
        b.setClickable(true);
        b.setFocusable(true);
        if (click != null) b.setOnClickListener(click);
        return b;
    }

    public static TextView chip(Context c, String label, boolean selected) {
        TextView t = text(c, label, 13f, selected ? ON_PRIMARY_CONTAINER : TEXT, selected ? TF_MEDIUM : TF_REGULAR);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 14), dp(c, 9), dp(c, 14), dp(c, 9));
        Drawable bg = selected ? pill(c, PRIMARY_CONTAINER) : pillStroke(c, INNER, OUTLINE);
        t.setBackground(rippleRound(bg, 0x44FFFFFF, c, 999));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView sectionTitle(Context c, String title) {
        return text(c, title, 18f, TEXT, TF_MEDIUM);
    }

    public static void systemBars(Activity a, int backgroundColor) {
        Window w = a.getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(backgroundColor);
        View decor = w.getDecorView();
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        decor.setSystemUiVisibility(flags);
    }

    public static void statusBarInset(View view, final int extraTopDp) {
        // Deprecated inset getters are intentional: the project targets API 29 and keeps minSdk 26.
        view.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets insets) {
                int top = insets.getSystemWindowInsetTop();
                v.setPadding(v.getPaddingLeft(), top + dp(v.getContext(), extraTopDp), v.getPaddingRight(), v.getPaddingBottom());
                return insets;
            }
        });
    }
}
