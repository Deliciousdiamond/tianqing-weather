package com.deliciousdiamond.tianqing;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

/** Compact HSV picker that keeps custom solid backgrounds dark enough for the app's light text. */
public final class SolidColorPickerDialog {
    public interface OnColorPicked {
        void onColorPicked(int color);
    }

    private interface OnProgress {
        void onProgress(int progress);
    }

    /** Maximum HSV value; the dialog never produces a light background. */
    private static final float MAX_VALUE = 0.22f;

    private SolidColorPickerDialog() {}

    public static void show(final Activity activity, int initialColor, final OnColorPicked callback) {
        final float[] hsv = new float[3];
        Color.colorToHSV(0xFF000000 | (initialColor & 0x00FFFFFF), hsv);
        if (hsv[2] > MAX_VALUE) hsv[2] = MAX_VALUE;
        final int[] picked = {Color.HSVToColor(255, hsv)};

        final LinearLayout box = Ui.linear(activity, LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(activity, 20), Ui.dp(activity, 8), Ui.dp(activity, 20), Ui.dp(activity, 4));

        box.addView(Ui.text(activity, "背景预览", 11.5f, Ui.TEXT_3, Ui.TF_REGULAR), Ui.match(activity, 0, 6));
        final View preview = new View(activity);
        preview.setBackground(Ui.stroke(activity, picked[0], 0x33FFFFFF, 16, 1));
        box.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(activity, 64)));
        final TextView hex = Ui.number(activity, hex(picked[0]), 15f, Ui.TEXT, Ui.TF_MEDIUM);
        hex.setGravity(Gravity.CENTER);
        box.addView(hex, Ui.match(activity, 8, 6));

        final Runnable refresh = new Runnable() {
            @Override public void run() {
                picked[0] = Color.HSVToColor(255, hsv);
                preview.setBackground(Ui.stroke(activity, picked[0], 0x33FFFFFF, 16, 1));
                hex.setText(hex(picked[0]));
            }
        };

        int hue = Math.round(hsv[0]);
        if (hue >= 360) hue = 0;
        int saturation = Math.max(0, Math.min(100, Math.round(hsv[1] * 100f)));
        int brightness = Math.max(0, Math.min(100, Math.round(hsv[2] / MAX_VALUE * 100f)));

        addSlider(activity, box, "色相", 359, hue, "°", 1f, new OnProgress() {
            @Override public void onProgress(int value) {
                hsv[0] = value;
                refresh.run();
            }
        });
        addSlider(activity, box, "饱和度", 100, saturation, "%", 1f, new OnProgress() {
            @Override public void onProgress(int value) {
                hsv[1] = value / 100f;
                refresh.run();
            }
        });
        addSlider(activity, box, "亮度", 100, brightness, "%", MAX_VALUE * 100f, new OnProgress() {
            @Override public void onProgress(int value) {
                hsv[2] = value / 100f * MAX_VALUE;
                refresh.run();
            }
        });

        TextView note = Ui.text(activity,
                "亮度上限 22%，让纯色背景保持深色，浅色文字和卡片层次依然清晰。",
                11f, Ui.TEXT_3, Ui.TF_REGULAR);
        note.setLineSpacing(Ui.dp(activity, 2), 1f);
        box.addView(note, Ui.match(activity, 10, 0));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.addView(box, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(activity)
                .setTitle("自定义背景")
                .setView(scroll)
                .setNegativeButton("取消", null)
                .setPositiveButton("应用", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        callback.onColorPicked(picked[0]);
                    }
                })
                .show();
    }

    private static void addSlider(final Activity activity, LinearLayout parent, final String name,
                                  int max, int initial, final String unit, final float factor,
                                  final OnProgress listener) {
        final TextView value = Ui.text(activity, label(name, initial, factor, unit),
                12f, Ui.TEXT_2, Ui.TF_REGULAR);
        parent.addView(value, Ui.match(activity, 12, 0));
        SeekBar bar = new SeekBar(activity);
        bar.setMax(max);
        bar.setProgress(initial);
        bar.setContentDescription(name);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                value.setText(label(name, progress, factor, unit));
                listener.onProgress(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        parent.addView(bar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private static String label(String name, int progress, float factor, String unit) {
        return name + " " + Math.round(progress * factor) + unit;
    }

    private static String hex(int color) {
        return String.format(Locale.US, "#%06X", color & 0x00FFFFFF);
    }
}
