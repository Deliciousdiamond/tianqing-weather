package com.deliciousdiamond.tianqing;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;

/** Bottom-sheet style day detail with all forecast fields for one day. */
public final class DayDetailDialog extends Dialog {
    private final Model.Day day;
    private final Model.Forecast forecast;
    private final LocalDate date;
    private final int index;
    private final int tempUnit;
    private final int windUnit;

    public DayDetailDialog(Context c, Model.Forecast forecast, int index, int tempUnit, int windUnit) {
        super(c);
        this.forecast = forecast;
        this.day = forecast.daily.get(index);
        this.date = TimeUtils.parseDate(day.date);
        this.index = index;
        this.tempUnit = tempUnit;
        this.windUnit = windUnit;
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w = getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setDimAmount(0.62f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setGravity(Gravity.BOTTOM);
        }
        Context c = getContext();
        LocalDate today = WeatherInsights.cityToday(forecast);

        LinearLayout sheet = Ui.linear(c, LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF172230);
        bg.setCornerRadii(new float[]{Ui.dp(c, 30), Ui.dp(c, 30), Ui.dp(c, 30), Ui.dp(c, 30), 0, 0, 0, 0});
        sheet.setBackground(bg);
        sheet.setPadding(Ui.dp(c, 20), Ui.dp(c, 10), Ui.dp(c, 20), Ui.dp(c, 22));

        // drag handle
        View handle = new View(c);
        handle.setBackground(Ui.pill(c, 0x4DFFFFFF));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(Ui.dp(c, 38), Ui.dp(c, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.topMargin = Ui.dp(c, 2);
        hlp.bottomMargin = Ui.dp(c, 10);
        sheet.addView(handle, hlp);

        // header
        LinearLayout header = Ui.linear(c, LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        String dayName = TimeUtils.dayName(date, today);
        String title = date == null ? day.date : (("今天".equals(dayName) || "明天".equals(dayName) || "后天".equals(dayName))
                ? dayName + " · " + TimeUtils.dateLabel(date) : TimeUtils.dateLabel(date) + " · " + dayName);
        TextView titleView = Ui.text(c, title, 20f, Ui.TEXT, Ui.TF_MEDIUM);
        header.addView(titleView, Ui.weight(c, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        android.widget.ImageButton close = Ui.iconButton(c, R.drawable.ic_close, "关闭");
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dismiss(); } });
        header.addView(close);
        sheet.addView(header);

        // summary row
        LinearLayout summary = Ui.linear(c, LinearLayout.HORIZONTAL);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        WeatherIconView icon = new WeatherIconView(c, day.weatherCode, true);
        summary.addView(icon, new LinearLayout.LayoutParams(Ui.dp(c, 82), Ui.dp(c, 82)));
        LinearLayout info = Ui.linear(c, LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(c, 8), 0, 0, 0);
        TextView cond = Ui.text(c, WeatherCodes.label(day.weatherCode), 21f, Ui.TEXT, Ui.TF_MEDIUM);
        info.addView(cond);
        TextView hiLo = Ui.number(c, "最高 " + Units.tempText(day.temperatureMax, tempUnit) + "  ·  最低 " + Units.tempText(day.temperatureMin, tempUnit), 14f, Ui.TEXT_2, Ui.TF_REGULAR);
        info.addView(hiLo, Ui.lp(c, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 0));
        TextView feels = Ui.number(c, "体感 " + Units.tempText(day.apparentMin, tempUnit) + " ~ " + Units.tempText(day.apparentMax, tempUnit), 12.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        info.addView(feels, Ui.lp(c, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 5, 0, 0));
        summary.addView(info, Ui.weight(c, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
        sheet.addView(summary, Ui.match(c, 2, 14));

        // details
        LinearLayout box = Ui.linear(c, LinearLayout.VERTICAL);
        box.setBackground(Ui.stroke(c, 0x10FFFFFF, 0x1AFFFFFF, 22, 1));
        box.setPadding(Ui.dp(c, 14), Ui.dp(c, 4), Ui.dp(c, 14), Ui.dp(c, 4));
        String rainSnow = Units.precip(day.precipitationSum);
        if (!Double.isNaN(day.snowfallSum) && day.snowfallSum > 0.05) rainSnow += "（降雪 " + Units.round1(day.snowfallSum) + " cm）";
        addRow(c, box, "降水概率", Units.percent(day.precipitationProbabilityMax), false);
        addRow(c, box, "累计降水", rainSnow, false);
        addRow(c, box, "降水时长", Double.isNaN(day.precipitationHours) ? "--" : Math.round(day.precipitationHours) + " 小时", false);
        addRow(c, box, "最大风速", Units.windDirection(day.windDirectionDominant) + " " + Units.windText(day.windSpeedMax, windUnit), false);
        addRow(c, box, "阵风", Units.windText(day.windGustMax, windUnit), false);
        addRow(c, box, "紫外线", Units.uvValue(day.uvIndexMax) + " · " + Units.uvLevel(day.uvIndexMax), false);
        addRow(c, box, "日出 / 日落", TimeUtils.formatTime(day.sunrise) + " / " + TimeUtils.formatTime(day.sunset), false);
        addRow(c, box, "白昼时长", TimeUtils.daylightCN(day), false);
        TimeUtils.Moon moon = TimeUtils.moonPhase(date);
        addRow(c, box, "月相", moon.name + " · " + Math.round(moon.illumination * 100) + "%", true);
        sheet.addView(box);

        // complete button
        TextView done = Ui.tonalButton(c, "完成", new View.OnClickListener() {
            @Override public void onClick(View v) { dismiss(); }
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 48));
        dlp.topMargin = Ui.dp(c, 16);
        sheet.addView(done, dlp);

        MaxHeightScrollView sv = new MaxHeightScrollView(c, (int) (c.getResources().getDisplayMetrics().heightPixels * 0.92f));
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        sv.addView(sheet, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(sv);
        setCanceledOnTouchOutside(true);
    }

    private void addRow(Context c, LinearLayout parent, String label, String value, boolean last) {
        LinearLayout row = Ui.linear(c, LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(c, 11), 0, Ui.dp(c, 11));
        TextView l = Ui.text(c, label, 13f, Ui.TEXT_3, Ui.TF_REGULAR);
        row.addView(l, new LinearLayout.LayoutParams(Ui.dp(c, 86), ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView v = Ui.text(c, value, 13.5f, Ui.TEXT, Ui.TF_MEDIUM);
        v.setGravity(Gravity.END);
        row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(row);
        if (!last) {
            View line = new View(c);
            line.setBackgroundColor(0x10FFFFFF);
            parent.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(c, 0.6f))));
        }
    }

    @Override public void show() {
        super.show();
        Window w = getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private static final class MaxHeightScrollView extends ScrollView {
        private final int maxHeight;
        MaxHeightScrollView(Context c, int maxHeight) {
            super(c);
            this.maxHeight = maxHeight;
        }
        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            if (getMeasuredHeight() > maxHeight) {
                setMeasuredDimension(getMeasuredWidth(), maxHeight);
            }
        }
    }
}
