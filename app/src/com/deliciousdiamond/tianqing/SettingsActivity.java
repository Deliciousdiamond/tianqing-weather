package com.deliciousdiamond.tianqing;

import android.app.Activity;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import java.util.Locale;

/** User preferences: units, solid background, data mode, daily reminder and about data. */
public final class SettingsActivity extends Activity {
    private static final int REQ_NOTIFY = 3001;
    private static final int[] BACKGROUND_PRESETS = {
            0xFF080E17, 0xFF0A1A2F, 0xFF071C16, 0xFF151022,
            0xFF121214, 0xFF1A130F, 0xFF0F1D24, 0xFF1C1114
    };
    private static final String[] BACKGROUND_NAMES = {
            "墨夜", "深海", "墨绿", "暮紫", "炭黑", "暖棕", "烟蓝", "暗红"
    };

    private FrameLayout root;
    private LinearLayout topBar;
    private LinearLayout content;
    private SegmentedControl tempSeg;
    private SegmentedControl windSeg;
    private SegmentedControl dataSeg;
    private M3SwitchView notifySwitch;
    private TextView notifyTimeView;
    private TextView notifyHint;
    private FlowLayout swatchFlow;
    private TextView backgroundHex;
    private int tempUnit;
    private int windUnit;
    private boolean offline;
    private int backgroundColor;
    private int notifyHour;
    private int notifyMinute;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        backgroundColor = CityStore.getBackgroundColor(this);
        Ui.systemBars(this, backgroundColor);
        tempUnit = CityStore.getTempUnit(this);
        windUnit = CityStore.getWindUnit(this);
        offline = CityStore.isOfflineMode(this);
        notifyHour = CityStore.getNotifyHour(this);
        notifyMinute = CityStore.getNotifyMinute(this);

        root = new FrameLayout(this);
        root.setBackgroundColor(backgroundColor);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        root.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(8), dp(8), dp(12), dp(8));
        ImageButton back = Ui.iconButton(this, R.drawable.ic_arrow_back, "返回");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        topBar.addView(back);
        TextView title = Ui.text(this, "设置", 22f, Ui.TEXT, Ui.TF_MEDIUM);
        topBar.addView(title, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
        column.addView(topBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(6), dp(16), dp(32));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        column.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        buildCards();
        setContentView(root);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top = insets.getSystemWindowInsetTop();
                topBar.setPadding(dp(8), top + dp(8), dp(12), dp(8));
                content.setPadding(dp(16), dp(6), dp(16), dp(32) + insets.getSystemWindowInsetBottom());
                return insets;
            }
        });
        root.requestApplyInsets();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.cardBackground(this));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        return c;
    }

    private void addCard(View c) {
        content.addView(c, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 12));
    }

    private void addHeader(LinearLayout card, String title, String caption) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.sectionTitle(this, title);
        t.setSingleLine(true);
        row.addView(t, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        if (caption != null) {
            TextView c = Ui.text(this, caption, 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
            c.setSingleLine(true);
            row.addView(c);
        }
        card.addView(row, Ui.match(this, 0, 10));
    }

    private LinearLayout labelBlock(String title, String caption) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.addView(Ui.text(this, title, 14f, Ui.TEXT, Ui.TF_MEDIUM));
        if (caption != null) {
            TextView c = Ui.text(this, caption, 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
            c.setLineSpacing(dp(2), 1f);
            b.addView(c, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 0));
        }
        return b;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(0x14FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.6f)));
        lp.topMargin = dp(14);
        lp.bottomMargin = dp(14);
        v.setLayoutParams(lp);
        return v;
    }

    private void buildCards() {
        // Units
        LinearLayout units = card();
        addHeader(units, "单位", "即时生效");
        units.addView(labelBlock("温度单位", "主界面、图表与提醒统一使用"));
        tempSeg = new SegmentedControl(this);
        tempSeg.setOptions(new String[]{"°C", "°F"}, tempUnit == Units.TEMP_F ? 1 : 0);
        tempSeg.setOnSelectListener(new SegmentedControl.OnSelectListener() {
            @Override public void onSelect(int index) {
                tempUnit = index == 1 ? Units.TEMP_F : Units.TEMP_C;
                CityStore.setTempUnit(SettingsActivity.this, tempUnit);
            }
        });
        units.addView(tempSeg, Ui.match(this, 8, 4));
        units.addView(divider());
        units.addView(labelBlock("风速单位", "风速、阵风与生活提示同步换算"));
        windSeg = new SegmentedControl(this);
        windSeg.setOptions(new String[]{Units.windUnitSeg(Units.WIND_KMH), Units.windUnitSeg(Units.WIND_MS),
                Units.windUnitSeg(Units.WIND_MPH), Units.windUnitSeg(Units.WIND_BEAUFORT)}, windUnit);
        windSeg.setOnSelectListener(new SegmentedControl.OnSelectListener() {
            @Override public void onSelect(int index) {
                windUnit = index;
                CityStore.setWindUnit(SettingsActivity.this, index);
            }
        });
        units.addView(windSeg, Ui.match(this, 8, 0));
        addCard(units);

        buildBackgroundCard();

        // Data
        LinearLayout data = card();
        addHeader(data, "数据", null);
        data.addView(labelBlock("数据模式", "在线优先会请求实时数据，失败时回退缓存或本机演示；离线演示不访问网络。"));
        dataSeg = new SegmentedControl(this);
        dataSeg.setOptions(new String[]{"在线优先", "离线演示"}, offline ? 1 : 0);
        dataSeg.setOnSelectListener(new SegmentedControl.OnSelectListener() {
            @Override public void onSelect(int index) {
                offline = index == 1;
                CityStore.setOfflineMode(SettingsActivity.this, offline);
                toast(offline ? "已切换为离线演示，不访问网络" : "已切换为在线优先，返回后更新天气");
            }
        });
        data.addView(dataSeg, Ui.match(this, 8, 0));
        addCard(data);

        // Reminders
        LinearLayout reminders = card();
        addHeader(reminders, "每日天气提醒", null);
        notifySwitch = new M3SwitchView(this);
        notifySwitch.setChecked(CityStore.isNotifyEnabled(this), false);
        notifySwitch.setOnCheckedChangeListener(new M3SwitchView.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(boolean checked) {
                if (checked) enableNotifications(); else disableNotifications();
            }
        });
        LinearLayout notifyRow = new LinearLayout(this);
        notifyRow.setOrientation(LinearLayout.HORIZONTAL);
        notifyRow.setGravity(Gravity.CENTER_VERTICAL);
        notifyRow.addView(labelBlock("开启每日提醒", "每天推送一次天气摘要，点击通知可直达主界面"),
                Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        notifyRow.addView(notifySwitch);
        reminders.addView(notifyRow);
        reminders.addView(divider());
        LinearLayout timeRow = new LinearLayout(this);
        timeRow.setOrientation(LinearLayout.HORIZONTAL);
        timeRow.setGravity(Gravity.CENTER_VERTICAL);
        timeRow.setPadding(dp(0), dp(4), dp(0), dp(4));
        timeRow.setClickable(true);
        timeRow.setFocusable(true);
        timeRow.setBackground(Ui.rippleRound(Ui.round(this, Color.TRANSPARENT, 16), 0x22FFFFFF, this, 16));
        timeRow.addView(labelBlock("提醒时间", "以设备本地时间为准，系统可能略有延迟"),
                Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        notifyTimeView = Ui.number(this, String.format(Locale.US, "%02d:%02d", notifyHour, notifyMinute), 20f, Ui.PRIMARY, Ui.TF_MEDIUM);
        timeRow.addView(notifyTimeView);
        timeRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickTime(); }
        });
        reminders.addView(timeRow, Ui.match(this, 0, 0));
        notifyHint = Ui.text(this, "提醒会尝试在后台更新天气；网络不可用时显示最近缓存。", 11f, Ui.TEXT_3, Ui.TF_REGULAR);
        notifyHint.setLineSpacing(dp(2), 1f);
        reminders.addView(notifyHint, Ui.match(this, 8, 0));
        addCard(reminders);

        buildAboutDataCard();
    }

    private void buildBackgroundCard() {
        LinearLayout background = card();
        addHeader(background, "背景", "纯色 · 即时生效");
        background.addView(labelBlock("纯色背景", "极简纯色，不使用图片、渐变或动态效果。自定义背景限定在深色范围，保证浅色文字清晰。"));
        LinearLayout current = new LinearLayout(this);
        current.setOrientation(LinearLayout.HORIZONTAL);
        current.setGravity(Gravity.CENTER_VERTICAL);
        current.addView(Ui.text(this, "当前背景", 11.5f, Ui.TEXT_3, Ui.TF_REGULAR),
                Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        backgroundHex = Ui.number(this, hexColor(backgroundColor), 14f, Ui.PRIMARY, Ui.TF_MEDIUM);
        current.addView(backgroundHex);
        background.addView(current, Ui.match(this, 12, 6));

        swatchFlow = new FlowLayout(this);
        background.addView(swatchFlow, Ui.match(this, 0, 0));
        refreshBackgroundSwatches();

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView custom = Ui.tonalButton(this, "自定义颜色", new View.OnClickListener() {
            @Override public void onClick(View v) { openColorPicker(); }
        });
        actions.addView(custom);
        TextView reset = Ui.textButton(this, "恢复默认", Ui.PRIMARY, new View.OnClickListener() {
            @Override public void onClick(View v) { applyBackgroundColor(CityStore.DEFAULT_BACKGROUND); }
        });
        actions.addView(reset, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
        background.addView(actions, Ui.match(this, 12, 0));
        addCard(background);
    }

    private void refreshBackgroundSwatches() {
        if (swatchFlow == null) return;
        swatchFlow.removeAllViews();
        boolean presetSelected = false;
        for (int i = 0; i < BACKGROUND_PRESETS.length; i++) {
            boolean selected = BACKGROUND_PRESETS[i] == backgroundColor;
            if (selected) presetSelected = true;
            swatchFlow.addView(backgroundSwatch(BACKGROUND_PRESETS[i], BACKGROUND_NAMES[i], selected));
        }
        if (!presetSelected) {
            swatchFlow.addView(backgroundSwatch(backgroundColor, "自定义", true));
        }
        if (backgroundHex != null) backgroundHex.setText(hexColor(backgroundColor));
    }

    private View backgroundSwatch(final int color, String name, boolean selected) {
        FrameLayout swatch = new FrameLayout(this);
        swatch.setLayoutParams(new ViewGroup.LayoutParams(dp(44), dp(44)));
        GradientDrawable shape = Ui.oval(this, color);
        shape.setStroke(Math.max(1, dp(selected ? 2.5f : 1f)), selected ? Ui.PRIMARY : 0x33FFFFFF);
        swatch.setBackground(Ui.rippleCircle(shape, 0x44FFFFFF));
        swatch.setClickable(true);
        swatch.setFocusable(true);
        swatch.setContentDescription("背景颜色 " + name + (selected ? "，已选中" : ""));
        if (selected) {
            ImageView check = new ImageView(this);
            check.setImageResource(R.drawable.ic_check);
            check.setColorFilter(Ui.TEXT);
            check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            swatch.addView(check, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        }
        swatch.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyBackgroundColor(color); }
        });
        return swatch;
    }

    private void applyBackgroundColor(int color) {
        backgroundColor = 0xFF000000 | (color & 0x00FFFFFF);
        CityStore.setBackgroundColor(this, backgroundColor);
        root.setBackgroundColor(backgroundColor);
        Ui.systemBars(this, backgroundColor);
        refreshBackgroundSwatches();
    }

    private void openColorPicker() {
        SolidColorPickerDialog.show(this, backgroundColor, new SolidColorPickerDialog.OnColorPicked() {
            @Override public void onColorPicked(int color) { applyBackgroundColor(color); }
        });
    }

    private static String hexColor(int color) {
        return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
    }

    private void buildAboutDataCard() {
        LinearLayout about = card();
        addHeader(about, "关于数据", "仅本机计算");
        TextView body = Ui.text(this,
                "天气与空气质量数据由 Open-Meteo 提供（CC BY 4.0）。单位换算、图表与生活指数都在本机完成；离线演示数据由本机生成，不代表真实预报。\n\n"
                        + "城市搜索会向 Open-Meteo 地理编码服务发送查询词；定位仅用于确定当前城市。城市收藏、设置与天气缓存都保存在本机应用的私有目录，不会上传到任何自有服务器。",
                12.5f, Ui.TEXT_2, Ui.TF_REGULAR);
        body.setLineSpacing(dp(3), 1f);
        about.addView(body);
        TextView widgetNote = Ui.text(this, "桌面小组件：长按桌面空白处 → 小组件 → 天青天气 · 当前天气。", 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        widgetNote.setLineSpacing(dp(2), 1f);
        about.addView(widgetNote, Ui.match(this, 10, 0));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        TextView share = Ui.tonalButton(this, "分享天气", new View.OnClickListener() {
            @Override public void onClick(View v) { shareWeather(); }
        });
        buttons.addView(share);
        TextView link = Ui.textButton(this, "访问 Open-Meteo", Ui.PRIMARY, new View.OnClickListener() {
            @Override public void onClick(View v) { openSource(); }
        });
        buttons.addView(link, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
        about.addView(buttons, Ui.match(this, 10, 0));

        TextView version = Ui.text(this, "天青天气 1.0.2 · 本地缓存 10 分钟", 10.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        version.setGravity(Gravity.CENTER);
        about.addView(version, Ui.match(this, 12, 0));
        addCard(about);
    }

    private void shareWeather() {
        Model.City city = CityStore.getSelected(this);
        if (city == null) {
            toast("还没有选择城市");
            return;
        }
        Model.Forecast f = WeatherRepository.get(this).loadLocalOnly(city, CityStore.isOfflineMode(this));
        if (f == null || f.current == null) {
            toast("暂无天气数据，请先在主界面刷新天气");
            return;
        }
        int tempUnit = CityStore.getTempUnit(this);
        Model.Current cur = f.current;
        Model.Day day0 = f.daily.isEmpty() ? null : f.daily.get(0);
        StringBuilder sb = new StringBuilder();
        sb.append("【天青天气】").append(f.city.name).append(" ")
                .append(TimeUtils.formatDateTimeCN(TimeUtils.nowAt(f.utcOffsetSeconds))).append("\n");
        sb.append("当前 ").append(Units.tempWithUnit(cur.temperature, tempUnit)).append(" ")
                .append(WeatherCodes.label(cur.weatherCode));
        if (!Double.isNaN(cur.apparentTemperature)) {
            sb.append("，体感 ").append(Units.tempWithUnit(cur.apparentTemperature, tempUnit));
        }
        sb.append("。");
        if (day0 != null) {
            sb.append("今日 ").append(Units.tempText(day0.temperatureMin, tempUnit)).append(" ~ ")
                    .append(Units.tempText(day0.temperatureMax, tempUnit))
                    .append("，降水概率 ").append(Units.percent(day0.precipitationProbabilityMax)).append("。");
        }
        sb.append("\n").append(WeatherInsights.heroSummary(f, tempUnit));
        sb.append("\n").append(WeatherInsights.precipSummary(f));
        if (f.air != null && !Double.isNaN(f.air.usAqi)) {
            sb.append("\n空气质量：").append(Units.aqiLevel(f.air.usAqi)).append("（AQI ")
                    .append(Math.round(f.air.usAqi)).append("）");
        }
        if (f.demo) sb.append("\n（离线演示数据，非实时）");
        sb.append("\n—— 来自天青天气");
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, sb.toString());
        try {
            startActivity(Intent.createChooser(send, "分享天气"));
        } catch (ActivityNotFoundException e) {
            toast("没有可用的分享应用");
        }
    }

    private void openSource() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/")));
        } catch (ActivityNotFoundException e) {
            toast("无法打开浏览器");
        }
    }

    private void pickTime() {
        TimePickerDialog dialog = new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                notifyHour = hourOfDay;
                notifyMinute = minute;
                CityStore.setNotifyTime(SettingsActivity.this, hourOfDay, minute);
                if (notifyTimeView != null) notifyTimeView.setText(String.format(Locale.US, "%02d:%02d", hourOfDay, minute));
                if (CityStore.isNotifyEnabled(SettingsActivity.this)) WeatherAlarmScheduler.reschedule(SettingsActivity.this);
            }
        }, notifyHour, notifyMinute, true);
        dialog.show();
    }

    private void enableNotifications() {
        CityStore.setNotifyEnabled(this, true);
        // Creating the channel is also what makes Android 13+ show its notification permission prompt
        // for apps that target API 32 or lower (this build targets API 29).
        WeatherAlarmScheduler.ensureChannel(this);
        WeatherAlarmScheduler.schedule(this);
        notifySwitch.setChecked(true, true);
        toast("已开启每日天气提醒");
        if (notifyHint != null) notifyHint.postDelayed(new Runnable() {
            @Override public void run() { refreshNotifyHint(); }
        }, 1800);
    }

    private void disableNotifications() {
        CityStore.setNotifyEnabled(this, false);
        WeatherAlarmScheduler.cancel(this);
        notifySwitch.setChecked(false, true);
        refreshNotifyHint();
        toast("已关闭每日天气提醒");
    }

    private void refreshNotifyHint() {
        if (notifyHint == null) return;
        boolean enabled = CityStore.isNotifyEnabled(this);
        if (!enabled) {
            notifyHint.setText("提醒会尝试在后台更新天气；网络不可用时显示最近缓存。");
            return;
        }
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        boolean allowed = nm != null && nm.areNotificationsEnabled();
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                allowed = allowed && checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
            } catch (Exception ignored) {}
        }
        if (!allowed) {
            notifyHint.setText("提醒已开启，但系统尚未允许发送通知。请到系统设置 → 通知中允许天青天气发送通知。");
        } else {
            String t = String.format(Locale.US, "%02d:%02d", CityStore.getNotifyHour(this), CityStore.getNotifyMinute(this));
            notifyHint.setText("已开启：每天约 " + t + " 发送一次本地天气摘要。可在系统设置中调整通知样式。");
        }
    }

    @Override protected void onResume() {
        super.onResume();
        int newBackground = CityStore.getBackgroundColor(this);
        if (newBackground != backgroundColor) {
            backgroundColor = newBackground;
            root.setBackgroundColor(backgroundColor);
            Ui.systemBars(this, backgroundColor);
            refreshBackgroundSwatches();
        }
        refreshNotifyHint();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
