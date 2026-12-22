package com.deliciousdiamond.tianqing;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Home screen: live/offline weather, hourly + 16-day forecasts, charts, AQI and lifestyle indices. */
public final class MainActivity extends Activity {
    private FrameLayout root;
    private WeatherSkyView sky;
    private ScrollView scroll;
    private LinearLayout content;
    private LinearLayout topBar;
    private LinearLayout loadingView;
    private LinearLayout cityPill;
    private TextView topCity;
    private TextView topStatus;
    private TextView loadingTitle;
    private TextView loadingCity;
    private ImageButton refreshBtn;
    private WeatherRepository repo;
    private Model.Forecast forecast;
    private Model.City currentCity;
    private int tempUnit = Units.TEMP_C;
    private int windUnit = Units.WIND_KMH;
    private boolean offlineMode;
    private boolean animEnabled = true;
    private boolean loading;
    private boolean dailyExpanded;
    private boolean hasResumed;
    private long reqSeq;
    private String currentNotice = "";
    private ObjectAnimator refreshAnim;
    private HourlyChartView hourlyChart;
    private HourlyStripView hourlyStrip;
    private HorizontalScrollView hourlyStripScroll;
    private TextView hourlyDetail;
    private List<Model.Hour> hours24 = new ArrayList<>();
    private int selectedHour;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.systemBars(this);
        repo = WeatherRepository.get(this);
        buildRoot();
        setContentView(root);
        setupInsets();
        readPrefs();
        currentCity = CityStore.getSelected(this);
        updateTopBar();
        loadWeather(false, false);
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private void readPrefs() {
        tempUnit = CityStore.getTempUnit(this);
        windUnit = CityStore.getWindUnit(this);
        offlineMode = CityStore.isOfflineMode(this);
        animEnabled = CityStore.isAnimationEnabled(this);
        if (sky != null) sky.setAnimated(animEnabled);
    }

    private void buildRoot() {
        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF080E17);

        sky = new WeatherSkyView(this);
        root.addView(sky, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(72), 0, dp(28));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildLoadingView();
        root.addView(loadingView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildTopBar();
        root.addView(topBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void buildLoadingView() {
        loadingView = new LinearLayout(this);
        loadingView.setOrientation(LinearLayout.VERTICAL);
        loadingView.setGravity(Gravity.CENTER);
        loadingView.setBackgroundColor(0x66070D16);
        loadingView.setClickable(true);
        loadingView.setVisibility(View.GONE);
        loadingTitle = Ui.text(this, "正在获取天气", 17f, Ui.TEXT, Ui.TF_MEDIUM);
        loadingTitle.setGravity(Gravity.CENTER);
        loadingView.addView(loadingTitle, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
        loadingCity = Ui.text(this, "", 12.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        loadingCity.setGravity(Gravity.CENTER);
        loadingView.addView(loadingCity, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 0));
        ProgressBar spinner = new ProgressBar(this);
        spinner.setIndeterminate(true);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(Ui.PRIMARY));
        loadingView.addView(spinner, Ui.lp(this, dp(34), dp(34), 0, 18, 0, 0));
    }

    private void buildTopBar() {
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable barBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xF0070D16, 0xB3070D16, 0x00070D16});
        topBar.setBackground(barBg);

        cityPill = new LinearLayout(this);
        cityPill.setOrientation(LinearLayout.HORIZONTAL);
        cityPill.setGravity(Gravity.CENTER_VERTICAL);
        cityPill.setPadding(dp(10), dp(6), dp(8), dp(6));
        cityPill.setBackground(Ui.rippleRound(Ui.pillStroke(this, 0x26FFFFFF, 0x33FFFFFF), 0x44FFFFFF, this, 999));
        cityPill.setClickable(true);
        cityPill.setFocusable(true);
        cityPill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, CitiesActivity.class));
            }
        });
        ImageView pin = new ImageView(this);
        pin.setImageResource(R.drawable.ic_location);
        pin.setColorFilter(Ui.PRIMARY);
        pin.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        cityPill.addView(pin, new LinearLayout.LayoutParams(dp(18), dp(18)));

        LinearLayout cityTexts = new LinearLayout(this);
        cityTexts.setOrientation(LinearLayout.VERTICAL);
        cityTexts.setPadding(dp(6), 0, 0, 0);
        topCity = Ui.text(this, "天青天气", 16f, Ui.TEXT, Ui.TF_MEDIUM);
        topCity.setSingleLine(true);
        topCity.setEllipsize(TextUtils.TruncateAt.END);
        topCity.setMaxWidth(dp(132));
        cityTexts.addView(topCity);
        topStatus = Ui.text(this, "正在获取…", 10.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        topStatus.setSingleLine(true);
        topStatus.setEllipsize(TextUtils.TruncateAt.END);
        topStatus.setMaxWidth(dp(150));
        cityTexts.addView(topStatus, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 0));
        cityPill.addView(cityTexts);

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_keyboard_arrow_down);
        chevron.setColorFilter(Ui.TEXT_3);
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        cityPill.addView(chevron, Ui.lp(this, dp(18), dp(18), 2, 0, 0, 0));
        topBar.addView(cityPill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View spacer = new View(this);
        topBar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        refreshBtn = Ui.iconButton(this, R.drawable.ic_refresh, "刷新天气");
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { manualRefresh(); }
        });
        topBar.addView(refreshBtn);

        ImageButton settings = Ui.iconButton(this, R.drawable.ic_settings, "设置");
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        topBar.addView(settings, Ui.lp(this, dp(44), dp(44), 4, 0, 0, 0));
    }

    private void setupInsets() {
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top = insets.getSystemWindowInsetTop();
                topBar.setPadding(dp(12), top + dp(8), dp(12), dp(8));
                content.setPadding(0, top + dp(64), 0, dp(28) + insets.getSystemWindowInsetBottom());
                return insets;
            }
        });
        root.requestApplyInsets();
    }

    private void updateTopBar() {
        if (currentCity != null) {
            topCity.setText(currentCity.name);
            cityPill.setContentDescription("选择城市，当前 " + currentCity.name);
        }
        updateTopStatus();
    }

    private void updateTopStatus() {
        if (topStatus == null) return;
        String status;
        if (loading) status = forecast == null ? "正在获取…" : "正在更新…";
        else if (forecast == null) status = "正在获取…";
        else if (forecast.demo) status = "离线演示 · 非实时";
        else status = (forecast.fromCache ? "缓存 · " : "实时 · ")
                    + TimeUtils.formatUpdated(forecast.fetchedAt, forecast.utcOffsetSeconds) + " 更新";
        topStatus.setText(status);
        topStatus.setTextColor(forecast != null && forecast.demo ? Ui.TERTIARY : Ui.TEXT_3);
    }

    private void showLoading(boolean show) {
        if (loadingView == null) return;
        if (show) {
            loadingTitle.setText(offlineMode ? "正在生成离线演示" : "正在获取天气");
            loadingCity.setText(currentCity == null ? "" : currentCity.name);
            loadingView.setVisibility(View.VISIBLE);
            scroll.setVisibility(View.INVISIBLE);
        } else {
            loadingView.setVisibility(View.GONE);
            scroll.setVisibility(View.VISIBLE);
        }
    }

    private void loadWeather(boolean force, final boolean preserveScroll) {
        if (currentCity == null) return;
        loading = true;
        final long req = ++reqSeq;
        if (forecast == null) showLoading(true);
        updateTopBar();
        startRefreshAnimation();
        repo.load(currentCity, force, new WeatherRepository.Callback() {
            @Override public void onResult(Model.Forecast f, String notice) {
                if (req != reqSeq || isFinishing() || isDestroyed()) return;
                loading = false;
                stopRefreshAnimation();
                forecast = f;
                currentNotice = notice == null ? "" : notice;
                renderForecast(preserveScroll);
            }
        });
    }

    private void manualRefresh() {
        if (loading) return;
        loadWeather(true, true);
    }

    private void startRefreshAnimation() {
        if (refreshBtn == null) return;
        if (refreshAnim != null) refreshAnim.cancel();
        refreshBtn.setEnabled(false);
        refreshBtn.setAlpha(0.55f);
        refreshAnim = ObjectAnimator.ofFloat(refreshBtn, View.ROTATION, 0f, 360f);
        refreshAnim.setDuration(900);
        refreshAnim.setRepeatCount(ValueAnimator.INFINITE);
        refreshAnim.setInterpolator(new LinearInterpolator());
        refreshAnim.start();
    }

    private void stopRefreshAnimation() {
        if (refreshAnim != null) {
            refreshAnim.cancel();
            refreshAnim = null;
        }
        if (refreshBtn != null) {
            refreshBtn.setRotation(0f);
            refreshBtn.setEnabled(true);
            refreshBtn.setAlpha(1f);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        int newTemp = CityStore.getTempUnit(this);
        int newWind = CityStore.getWindUnit(this);
        boolean newOffline = CityStore.isOfflineMode(this);
        boolean newAnim = CityStore.isAnimationEnabled(this);
        if (newAnim != animEnabled) {
            animEnabled = newAnim;
            sky.setAnimated(newAnim);
        }
        Model.City selected = CityStore.getSelected(this);
        if (selected == null) return;
        boolean cityChanged = currentCity == null || !currentCity.id.equals(selected.id)
                || Math.abs(currentCity.lat - selected.lat) > 1e-6
                || Math.abs(currentCity.lon - selected.lon) > 1e-6
                || !currentCity.name.equals(selected.name);
        boolean unitsChanged = newTemp != tempUnit || newWind != windUnit;
        boolean modeChanged = newOffline != offlineMode;
        tempUnit = newTemp;
        windUnit = newWind;
        offlineMode = newOffline;
        if (cityChanged) {
            currentCity = selected;
            forecast = null;
            currentNotice = "";
            dailyExpanded = false;
            hours24 = new ArrayList<>();
            updateTopBar();
            loadWeather(false, false);
            hasResumed = true;
            return;
        }
        currentCity = selected;
        if (modeChanged) {
            loadWeather(true, true);
        } else if (unitsChanged && forecast != null) {
            renderForecast(true);
        }
        if (!hasResumed) {
            hasResumed = true;
            return;
        }
        if (!loading && !newOffline && forecast != null
                && System.currentTimeMillis() - forecast.fetchedAt > 10 * 60 * 1000L) {
            loadWeather(false, true);
        }
    }

    @Override protected void onDestroy() {
        reqSeq++;
        if (refreshAnim != null) {
            refreshAnim.cancel();
            refreshAnim = null;
        }
        super.onDestroy();
    }

    private void renderForecast(boolean preserveScroll) {
        if (forecast == null) return;
        int oldY = scroll.getScrollY();
        sky.configure(WeatherCodes.sceneFor(forecast));
        showLoading(false);
        content.removeAllViews();
        hours24 = new ArrayList<>();
        selectedHour = 0;
        hourlyChart = null;
        hourlyStrip = null;
        hourlyStripScroll = null;
        hourlyDetail = null;

        buildHero();
        buildNoticeCard();
        buildAlertsCard();
        buildPrecipCard();
        buildHourlyCard();
        buildDailyCard();
        buildSunCard();
        buildDetailsCard();
        buildAirCard();
        buildLifeCard();
        buildFooter();

        updateTopBar();
        WeatherWidgetProvider.updateAll(this, forecast, tempUnit);
        if (preserveScroll) {
            final int y = oldY;
            scroll.post(new Runnable() { @Override public void run() { scroll.scrollTo(0, y); } });
        } else {
            scroll.post(new Runnable() { @Override public void run() { scroll.scrollTo(0, 0); } });
            content.setAlpha(0.0f);
            content.animate().alpha(1.0f).setDuration(220).start();
        }
    }

    private LinearLayout card() {
        LinearLayout c = Ui.linear(this, LinearLayout.VERTICAL);
        c.setBackground(Ui.cardBackground(this));
        c.setPadding(dp(18), dp(18), dp(18), dp(18));
        return c;
    }

    private void addCard(View card) {
        content.addView(card, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0, 16, 12));
    }

    private LinearLayout sectionHeader(String title, String caption) {
        LinearLayout row = Ui.linear(this, LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.sectionTitle(this, title);
        t.setSingleLine(true);
        row.addView(t, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        if (caption != null && !caption.isEmpty()) {
            TextView c = Ui.text(this, caption, 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
            c.setSingleLine(true);
            c.setEllipsize(TextUtils.TruncateAt.END);
            c.setMaxWidth(dp(150));
            c.setGravity(Gravity.END);
            row.addView(c);
        }
        return row;
    }

    private void addHeader(LinearLayout card, String title, String caption) {
        card.addView(sectionHeader(title, caption), Ui.match(this, 0, 10));
    }

    private LinearLayout innerBox() {
        LinearLayout b = Ui.linear(this, LinearLayout.VERTICAL);
        b.setBackground(Ui.stroke(this, 0x10FFFFFF, 0x1AFFFFFF, 20, 1));
        b.setPadding(dp(12), dp(12), dp(12), dp(12));
        return b;
    }

    private void addStat(LinearLayout parent, String label, String value) {
        LinearLayout col = Ui.linear(this, LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView l = Ui.text(this, label, 11f, Ui.TEXT_3, Ui.TF_REGULAR);
        l.setGravity(Gravity.CENTER);
        col.addView(l);
        TextView v = Ui.number(this, value, 15f, Ui.TEXT, Ui.TF_MEDIUM);
        v.setGravity(Gravity.CENTER);
        v.setSingleLine(true);
        col.addView(v, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));
        parent.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private void buildHero() {
        Model.Current cur = forecast.current;
        Model.Day day0 = forecast.daily.isEmpty() ? null : forecast.daily.get(0);
        LocalDateTime now = TimeUtils.nowAt(forecast.utcOffsetSeconds);
        String updatePart;
        if (forecast.demo) updatePart = "离线演示 · 非实时";
        else updatePart = (forecast.fromCache ? "缓存 · " : "") + TimeUtils.formatUpdated(forecast.fetchedAt, forecast.utcOffsetSeconds) + " 更新";

        LinearLayout hero = Ui.linear(this, LinearLayout.VERTICAL);
        hero.addView(Ui.text(this, TimeUtils.formatDateTimeCN(now) + " · " + updatePart, 12.5f, Ui.TEXT_3, Ui.TF_REGULAR));

        LinearLayout main = Ui.linear(this, LinearLayout.HORIZONTAL);
        main.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout left = Ui.linear(this, LinearLayout.VERTICAL);
        TextView big = Ui.number(this, Units.tempText(cur.temperature, tempUnit), 90f, Ui.TEXT, Ui.TF_LIGHT);
        big.setMaxLines(1);
        big.setLineSpacing(0, 1f);
        big.setAutoSizeTextTypeUniformWithConfiguration(56, 90, 4, TypedValue.COMPLEX_UNIT_SP);
        left.addView(big, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        main.addView(left, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));

        LinearLayout right = Ui.linear(this, LinearLayout.VERTICAL);
        right.setGravity(Gravity.CENTER_HORIZONTAL);
        WeatherIconView icon = new WeatherIconView(this, cur.weatherCode, cur.isDay);
        right.addView(icon, new LinearLayout.LayoutParams(dp(96), dp(96)));
        TextView cond = Ui.text(this, WeatherCodes.label(cur.weatherCode), 18f, Ui.TEXT, Ui.TF_MEDIUM);
        cond.setGravity(Gravity.CENTER);
        cond.setSingleLine(true);
        right.addView(cond, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
        main.addView(right, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 0, 0));
        hero.addView(main, Ui.match(this, 2, 2));

        LinearLayout stats = Ui.linear(this, LinearLayout.HORIZONTAL);
        stats.setBackground(Ui.stroke(this, 0x12FFFFFF, 0x1AFFFFFF, 22, 1));
        stats.setPadding(dp(4), dp(12), dp(4), dp(12));
        addStat(stats, "体感", Units.tempText(cur.apparentTemperature, tempUnit));
        addStat(stats, "最高", day0 == null ? "--" : Units.tempText(day0.temperatureMax, tempUnit));
        addStat(stats, "最低", day0 == null ? "--" : Units.tempText(day0.temperatureMin, tempUnit));
        addStat(stats, "降水", day0 == null ? Units.percent(cur.precipProbability) : Units.percent(day0.precipitationProbabilityMax));
        hero.addView(stats, Ui.match(this, 10, 0));

        String summary = WeatherInsights.heroSummary(forecast, tempUnit);
        if (!summary.isEmpty()) {
            TextView s = Ui.text(this, summary, 14f, Ui.TEXT_2, Ui.TF_REGULAR);
            s.setLineSpacing(dp(3), 1f);
            hero.addView(s, Ui.match(this, 12, 0));
        }
        content.addView(hero, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 20, 2, 20, 10));
    }

    private void buildNoticeCard() {
        String msg = currentNotice;
        if (msg == null || msg.isEmpty()) {
            if (forecast.demo) msg = forecast.issue;
        }
        if (msg == null || msg.isEmpty()) return;
        LinearLayout box = Ui.linear(this, LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(Ui.stroke(this, 0xE64A3A16, 0x40FFE3A0, 24, 1));
        box.setPadding(dp(16), dp(13), dp(16), dp(13));
        View dot = new View(this);
        dot.setBackground(Ui.oval(this, Ui.TERTIARY));
        box.addView(dot, Ui.lp(this, dp(8), dp(8), 0, 0, 10, 0));
        TextView t = Ui.text(this, msg, 12.5f, Ui.ON_TERTIARY_CONTAINER, Ui.TF_REGULAR);
        t.setLineSpacing(dp(2), 1f);
        box.addView(t, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
        content.addView(box, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0, 16, 12));
    }

    private void buildAlertsCard() {
        List<WeatherInsights.Alert> alerts = WeatherInsights.alerts(forecast, tempUnit, windUnit);
        if (alerts.isEmpty()) return;
        LinearLayout c = card();
        addHeader(c, "天气提示", "未来 48 小时");
        for (int i = 0; i < alerts.size(); i++) {
            WeatherInsights.Alert a = alerts.get(i);
            LinearLayout row = Ui.linear(this, LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.TOP);
            View dot = new View(this);
            dot.setBackground(Ui.oval(this, a.color));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(9), dp(9));
            dlp.topMargin = dp(5);
            dlp.rightMargin = dp(10);
            row.addView(dot, dlp);
            LinearLayout texts = Ui.linear(this, LinearLayout.VERTICAL);
            TextView title = Ui.text(this, a.title, 14f, a.color, Ui.TF_MEDIUM);
            texts.addView(title);
            TextView detail = Ui.text(this, a.detail, 12.5f, Ui.TEXT_2, Ui.TF_REGULAR);
            detail.setLineSpacing(dp(2.5f), 1f);
            texts.addView(detail, Ui.match(this, 5, 0));
            row.addView(texts, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < alerts.size() - 1) rlp.bottomMargin = dp(12);
            c.addView(row, rlp);
        }
        addCard(c);
    }

    private void buildPrecipCard() {
        LinearLayout c = card();
        addHeader(c, "分钟级降水", "未来 3 小时 · 每 15 分钟");
        LinearLayout tip = Ui.linear(this, LinearLayout.HORIZONTAL);
        tip.setGravity(Gravity.CENTER_VERTICAL);
        tip.setBackground(Ui.stroke(this, 0x128AD8FF, 0x2E8AD8FF, 20, 1));
        tip.setPadding(dp(12), dp(12), dp(12), dp(12));
        View dot = new View(this);
        dot.setBackground(Ui.oval(this, 0xFF8AD8FF));
        tip.addView(dot, Ui.lp(this, dp(8), dp(8), 0, 0, 10, 0));
        TextView sum = Ui.text(this, WeatherInsights.precipSummary(forecast), 13f, Ui.TEXT, Ui.TF_REGULAR);
        sum.setLineSpacing(dp(2), 1f);
        tip.addView(sum, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
        c.addView(tip, Ui.match(this, 0, 4));
        if (!forecast.minutely.isEmpty()) {
            RainBarsView bars = new RainBarsView(this);
            bars.setData(forecast.minutely);
            c.addView(bars, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(74)));
        }
        addCard(c);
    }

    private void buildHourlyCard() {
        if (forecast.hourly.isEmpty() || forecast.hourly.size() < 2) return;
        int start = TimeUtils.findHourIndex(forecast.hourly, forecast.current.time);
        int end = Math.min(forecast.hourly.size(), start + 24);
        hours24 = new ArrayList<>(forecast.hourly.subList(start, end));
        if (hours24.size() < 2) return;
        selectedHour = 0;

        LinearLayout c = card();
        addHeader(c, "未来 24 小时", "点按查看逐小时");
        hourlyDetail = Ui.text(this, hourlyDetailText(0), 12.5f, Ui.TEXT_2, Ui.TF_REGULAR);
        hourlyDetail.setMaxLines(2);
        hourlyDetail.setEllipsize(TextUtils.TruncateAt.END);
        hourlyDetail.setMinHeight(dp(35));
        hourlyDetail.setLineSpacing(dp(2), 1f);
        c.addView(hourlyDetail, Ui.match(this, 0, 2));

        hourlyChart = new HourlyChartView(this);
        hourlyChart.setData(hours24, tempUnit);
        hourlyChart.setOnHourSelectedListener(new HourlyChartView.OnHourSelected() {
            @Override public void onHourSelected(int index) { selectHour(index, true); }
        });
        c.addView(hourlyChart, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(196)));

        hourlyStrip = new HourlyStripView(this);
        hourlyStrip.setData(hours24, tempUnit);
        hourlyStrip.setOnHourSelectedListener(new HourlyStripView.OnHourSelected() {
            @Override public void onHourSelected(int index) { selectHour(index, false); }
        });
        hourlyStripScroll = new HorizontalScrollView(this);
        hourlyStripScroll.setHorizontalScrollBarEnabled(false);
        hourlyStripScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        hourlyStripScroll.setClipToPadding(false);
        hourlyStripScroll.addView(hourlyStrip, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        c.addView(hourlyStripScroll, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 0));
        addCard(c);
    }

    private void selectHour(int index, boolean fromChart) {
        if (hours24.isEmpty()) return;
        selectedHour = Math.max(0, Math.min(hours24.size() - 1, index));
        if (hourlyDetail != null) hourlyDetail.setText(hourlyDetailText(selectedHour));
        if (fromChart) {
            if (hourlyStrip != null) hourlyStrip.setSelectedIndex(selectedHour);
            final HorizontalScrollView hsv = hourlyStripScroll;
            if (hsv != null && hourlyStrip != null) {
                final int itemW = hourlyStrip.getItemWidth();
                final int target = selectedHour * itemW - Math.max(0, hsv.getWidth() - itemW) / 2;
                hsv.post(new Runnable() {
                    @Override public void run() { hsv.smoothScrollTo(Math.max(0, target), 0); }
                });
            }
        } else if (hourlyChart != null) {
            hourlyChart.setSelectedIndex(selectedHour);
        }
    }

    private String hourlyDetailText(int index) {
        Model.Hour hr = hours24.get(index);
        String timeLabel = index == 0 ? "现在" : TimeUtils.formatTime(hr.time);
        String wind = (Double.isNaN(hr.windDirection) ? "" : Units.windDirection(hr.windDirection) + " ") + Units.windText(hr.windSpeed, windUnit);
        return timeLabel + " · " + WeatherCodes.label(hr.weatherCode) + " · " + Units.tempText(hr.temperature, tempUnit)
                + " · 降水 " + Units.percent(hr.precipitationProbability) + " · " + wind;
    }

    private void buildDailyCard() {
        if (forecast.daily.isEmpty()) return;
        final LinearLayout c = card();
        addHeader(c, "未来 " + forecast.daily.size() + " 天", "点按查看单日详情");
        final DailyForecastView dv = new DailyForecastView(this);
        final LocalDate today = WeatherInsights.cityToday(forecast);
        dv.setData(forecast.daily, today, tempUnit, forecast.current.temperature);
        dv.setShowCount(dailyExpanded ? forecast.daily.size() : Math.min(7, forecast.daily.size()));
        dv.setOnDayClickListener(new DailyForecastView.OnDayClick() {
            @Override public void onDayClick(int index, Model.Day day) {
                if (forecast == null || index < 0 || index >= forecast.daily.size()) return;
                new DayDetailDialog(MainActivity.this, forecast, index, tempUnit, windUnit).show();
            }
        });
        c.addView(dv, Ui.match(this, 0, 0));

        if (forecast.daily.size() > 7) {
            final TextView toggle = Ui.tonalButton(this, dailyExpanded ? "收起至 7 天" : "展开全部 " + forecast.daily.size() + " 天", null);
            toggle.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    dailyExpanded = !dailyExpanded;
                    int count = dailyExpanded ? forecast.daily.size() : Math.min(7, forecast.daily.size());
                    dv.setShowCount(count);
                    toggle.setText(dailyExpanded ? "收起至 7 天" : "展开全部 " + forecast.daily.size() + " 天");
                }
            });
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.gravity = Gravity.CENTER_HORIZONTAL;
            tlp.topMargin = dp(10);
            c.addView(toggle, tlp);
        }
        addCard(c);
    }

    private LinearLayout infoTile(String label, String value, String caption) {
        LinearLayout tile = Ui.linear(this, LinearLayout.VERTICAL);
        tile.setBackground(Ui.stroke(this, 0x10FFFFFF, 0x1AFFFFFF, 20, 1));
        tile.setPadding(dp(12), dp(12), dp(12), dp(12));
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.addView(Ui.text(this, label, 11f, Ui.TEXT_3, Ui.TF_REGULAR));
        TextView v = Ui.number(this, value, 15.5f, Ui.TEXT, Ui.TF_MEDIUM);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        tile.addView(v, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 5, 0, 0));
        TextView cap = Ui.text(this, caption, 11f, Ui.TEXT_3, Ui.TF_REGULAR);
        cap.setSingleLine(true);
        cap.setEllipsize(TextUtils.TruncateAt.END);
        tile.addView(cap, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));
        return tile;
    }

    private void buildSunCard() {
        if (forecast.daily.isEmpty()) return;
        Model.Day day = forecast.daily.get(0);
        LocalDate today = WeatherInsights.cityToday(forecast);
        TimeUtils.Moon moon = TimeUtils.moonPhase(today);
        LinearLayout c = card();
        addHeader(c, "日出日落", "今日");
        SunPathView path = new SunPathView(this);
        path.setData(day, forecast.utcOffsetSeconds);
        c.addView(path, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)));

        LinearLayout row = Ui.linear(this, LinearLayout.HORIZONTAL);
        LinearLayout dayTile = infoTile("白昼时长", TimeUtils.daylightCN(day), "日出 " + TimeUtils.formatTime(day.sunrise) + " · 日落 " + TimeUtils.formatTime(day.sunset));
        LinearLayout moonTile = infoTile("月相", moon.name, "照明度 " + Math.round(moon.illumination * 100) + "%");
        row.addView(dayTile, Ui.weight(this, 1f, dp(84), 0, 0, 5, 0));
        row.addView(moonTile, Ui.weight(this, 1f, dp(84), 5, 0, 0, 0));
        c.addView(row, Ui.match(this, 10, 0));
        addCard(c);
    }

    private LinearLayout metricTile(int iconKind, int iconColor, String label, String value, String caption) {
        LinearLayout tile = Ui.linear(this, LinearLayout.VERTICAL);
        tile.setBackground(Ui.stroke(this, 0x10FFFFFF, 0x16FFFFFF, 20, 1));
        tile.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout top = Ui.linear(this, LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LineIconView icon = new LineIconView(this, iconKind, iconColor);
        top.addView(icon, new LinearLayout.LayoutParams(dp(20), dp(20)));
        TextView labelView = Ui.text(this, label, 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        labelView.setSingleLine(true);
        labelView.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(labelView, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
        tile.addView(top);
        TextView valueView = Ui.number(this, value, 17f, Ui.TEXT, Ui.TF_MEDIUM);
        valueView.setSingleLine(true);
        valueView.setAutoSizeTextTypeUniformWithConfiguration(11, 17, 1, TypedValue.COMPLEX_UNIT_SP);
        tile.addView(valueView, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 7, 0, 0));
        TextView captionView = Ui.text(this, caption, 11f, Ui.TEXT_2, Ui.TF_REGULAR);
        captionView.setMaxLines(2);
        captionView.setEllipsize(TextUtils.TruncateAt.END);
        captionView.setLineSpacing(dp(1.5f), 1f);
        tile.addView(captionView, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));
        return tile;
    }

    private void addMetricRow(LinearLayout card, View left, View right, boolean last) {
        LinearLayout row = Ui.linear(this, LinearLayout.HORIZONTAL);
        row.addView(left, Ui.weight(this, 1f, dp(112), 0, 0, 5, 0));
        row.addView(right, Ui.weight(this, 1f, dp(112), 5, 0, 0, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (!last) lp.bottomMargin = dp(10);
        card.addView(row, lp);
    }

    private void buildDetailsCard() {
        Model.Current cur = forecast.current;
        LinearLayout c = card();
        addHeader(c, "天气详情", "当前观测");
        String uvValue = Double.isNaN(cur.uvIndex) ? "--" : Units.uvValue(cur.uvIndex) + " " + Units.uvLevel(cur.uvIndex);
        String windValue = Double.isNaN(cur.windDirection)
                ? Units.windText(cur.windSpeed, windUnit)
                : Units.windDirection(cur.windDirection) + " " + Units.windText(cur.windSpeed, windUnit);
        String windCaption = "阵风 " + Units.windText(cur.windGust, windUnit);
        LinearLayout t1 = metricTile(LineIconView.THERMO, Ui.TERTIARY, "体感温度", Units.tempText(cur.apparentTemperature, tempUnit),
                WeatherInsights.apparentCaption(cur.temperature, cur.apparentTemperature, tempUnit));
        LinearLayout t2 = metricTile(LineIconView.DROP, Ui.PRIMARY, "相对湿度", Units.percent(cur.humidity), Units.humidityAdvice(cur.humidity));
        addMetricRow(c, t1, t2, false);
        LinearLayout t3 = metricTile(LineIconView.WIND, Ui.SECONDARY, "风向风速", windValue, windCaption);
        LinearLayout t4 = metricTile(LineIconView.GAUGE, Ui.SECONDARY, "气压", Units.pressure(cur.pressure), "海平面气压 · " + Units.pressureTrend(cur.pressure));
        addMetricRow(c, t3, t4, false);
        LinearLayout t5 = metricTile(LineIconView.CLOUD, Ui.SECONDARY, "云量", Units.percent(cur.cloudCover), WeatherInsights.cloudCaption(cur.cloudCover));
        LinearLayout t6 = metricTile(LineIconView.EYE, Ui.PRIMARY, "能见度", Units.visibility(cur.visibility), WeatherInsights.visibilityCaption(cur.visibility));
        addMetricRow(c, t5, t6, false);
        LinearLayout t7 = metricTile(LineIconView.SUN, Ui.TERTIARY, "紫外线", uvValue, WeatherInsights.uvCaption(forecast));
        LinearLayout t8 = metricTile(LineIconView.DROP, Ui.SECONDARY, "露点温度", Units.tempText(cur.dewPoint, tempUnit), "露点越低，空气越干爽");
        addMetricRow(c, t7, t8, true);
        addCard(c);
    }

    private LinearLayout pollutantTile(String label, double value) {
        LinearLayout tile = Ui.linear(this, LinearLayout.VERTICAL);
        tile.setBackground(Ui.stroke(this, 0x0DFFFFFF, 0x14FFFFFF, 16, 1));
        tile.setPadding(dp(12), dp(10), dp(12), dp(10));
        tile.addView(Ui.text(this, label, 11f, Ui.TEXT_3, Ui.TF_REGULAR));
        String text = Double.isNaN(value) ? "--" : (value >= 100 ? String.valueOf(Math.round(value)) : String.format(Locale.US, "%.1f", value));
        TextView v = Ui.number(this, text, 14.5f, Ui.TEXT, Ui.TF_MEDIUM);
        v.setSingleLine(true);
        tile.addView(v, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 5, 0, 0));
        return tile;
    }

    private void addPollutantRow(LinearLayout card, View a, View b, View c, boolean last) {
        LinearLayout row = Ui.linear(this, LinearLayout.HORIZONTAL);
        row.addView(a, Ui.weight(this, 1f, dp(62), 0, 0, 4, 0));
        row.addView(b, Ui.weight(this, 1f, dp(62), 4, 0, 4, 0));
        row.addView(c, Ui.weight(this, 1f, dp(62), 4, 0, 0, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (!last) lp.bottomMargin = dp(8);
        card.addView(row, lp);
    }

    private void buildAirCard() {
        LinearLayout c = card();
        addHeader(c, "空气质量", "AQI 指数");
        Model.Air air = forecast.air;
        if (air == null || Double.isNaN(air.usAqi)) {
            LinearLayout box = innerBox();
            TextView t = Ui.text(this, "当前城市暂无空气质量数据，稍后刷新再试。", 13f, Ui.TEXT_2, Ui.TF_REGULAR);
            t.setLineSpacing(dp(2), 1f);
            box.addView(t);
            c.addView(box);
            addCard(c);
            return;
        }
        int color = Units.aqiColor(air.usAqi);
        LinearLayout top = Ui.linear(this, LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView aqiNum = Ui.number(this, String.valueOf(Math.round(air.usAqi)), 52f, color, Ui.TF_LIGHT);
        aqiNum.setSingleLine(true);
        aqiNum.setLineSpacing(0, 1f);
        top.addView(aqiNum);
        LinearLayout labelCol = Ui.linear(this, LinearLayout.VERTICAL);
        labelCol.setPadding(dp(12), 0, 0, 0);
        TextView level = Ui.text(this, Units.aqiLevel(air.usAqi), 13f, color, Ui.TF_MEDIUM);
        level.setGravity(Gravity.CENTER);
        level.setPadding(dp(12), dp(6), dp(12), dp(6));
        level.setBackground(Ui.pill(this, (color & 0x00FFFFFF) | 0x33000000));
        labelCol.addView(level, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView std = Ui.text(this, "空气质量指数 · 美国 AQI", 11f, Ui.TEXT_3, Ui.TF_REGULAR);
        labelCol.addView(std, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 0));
        top.addView(labelCol);
        c.addView(top, Ui.match(this, 0, 8));

        AqiBarView bar = new AqiBarView(this);
        bar.setAqi(air.usAqi);
        c.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(22)));

        TextView advice = Ui.text(this, Units.aqiAdvice(air.usAqi), 13f, Ui.TEXT_2, Ui.TF_REGULAR);
        advice.setLineSpacing(dp(2.5f), 1f);
        c.addView(advice, Ui.match(this, 8, 0));

        TextView caption = Ui.text(this, "主要污染物 · μg/m³", 11f, Ui.TEXT_3, Ui.TF_REGULAR);
        c.addView(caption, Ui.match(this, 14, 8));
        addPollutantRow(c, pollutantTile("PM2.5", air.pm25), pollutantTile("PM10", air.pm10), pollutantTile("O₃", air.ozone), false);
        addPollutantRow(c, pollutantTile("NO₂", air.no2), pollutantTile("SO₂", air.so2), pollutantTile("CO", air.co), true);
        addCard(c);
    }

    private View lifeTile(WeatherInsights.LifeIndex li) {
        FrameLayout tile = new FrameLayout(this);
        tile.setBackground(Ui.stroke(this, 0x10FFFFFF, 0x16FFFFFF, 20, 1));

        // A low-contrast item name sits behind the content as a watermark.
        TextView watermark = Ui.text(this, li.title, li.title.length() > 2 ? 30f : 34f, 0x24FFFFFF, Ui.TF_MEDIUM);
        watermark.setGravity(Gravity.END | Gravity.BOTTOM);
        watermark.setSingleLine(true);
        watermark.setEllipsize(TextUtils.TruncateAt.END);
        watermark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams watermarkLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        watermarkLp.setMargins(dp(10), 0, dp(12), dp(4));
        tile.addView(watermark, watermarkLp);

        LinearLayout body = Ui.linear(this, LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout top = Ui.linear(this, LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(Ui.oval(this, li.container));
        LineIconView lifeIcon = new LineIconView(this, lifeIconKind(li.title), li.onContainer);
        badge.addView(lifeIcon, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        top.addView(badge, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView title = Ui.text(this, li.title, 12.5f, Ui.TEXT_2, Ui.TF_REGULAR);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(title, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 0, 0));
        body.addView(top);
        TextView level = Ui.text(this, li.level, 16f, Ui.TEXT, Ui.TF_MEDIUM);
        level.setSingleLine(true);
        level.setEllipsize(TextUtils.TruncateAt.END);
        body.addView(level, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
        TextView advice = Ui.text(this, li.advice, 11f, Ui.TEXT_2, Ui.TF_REGULAR);
        advice.setMaxLines(2);
        advice.setEllipsize(TextUtils.TruncateAt.END);
        advice.setLineSpacing(dp(1.5f), 1f);
        body.addView(advice, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 0));
        tile.addView(body, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return tile;
    }

    private int lifeIconKind(String title) {
        if ("穿衣".equals(title)) return LineIconView.CLOTHES;
        if ("晨练".equals(title)) return LineIconView.SUNRISE;
        if ("紫外线".equals(title)) return LineIconView.SUN;
        if ("雨伞".equals(title)) return LineIconView.UMBRELLA;
        if ("洗车".equals(title)) return LineIconView.CAR;
        if ("晾晒".equals(title)) return LineIconView.HANGER;
        if ("感冒".equals(title)) return LineIconView.THERMO;
        if ("运动".equals(title)) return LineIconView.DUMBBELL;
        return LineIconView.SUN;
    }

    private void buildLifeCard() {
        List<WeatherInsights.LifeIndex> items = WeatherInsights.lifeIndices(forecast, tempUnit, windUnit);
        if (items.isEmpty()) return;
        LinearLayout c = card();
        addHeader(c, "生活指数", "今日建议 · 本机推算");
        for (int i = 0; i < items.size(); i += 2) {
            LinearLayout row = Ui.linear(this, LinearLayout.HORIZONTAL);
            row.addView(lifeTile(items.get(i)), Ui.weight(this, 1f, dp(124), 0, 0, 5, 0));
            if (i + 1 < items.size()) {
                row.addView(lifeTile(items.get(i + 1)), Ui.weight(this, 1f, dp(124), 5, 0, 0, 0));
            } else {
                View spacer = new View(this);
                row.addView(spacer, Ui.weight(this, 1f, dp(124), 5, 0, 0, 0));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i + 2 < items.size()) lp.bottomMargin = dp(10);
            c.addView(row, lp);
        }
        addCard(c);
    }

    private void buildFooter() {
        LinearLayout c = card();
        addHeader(c, "关于数据", "仅本机计算");
        TextView note = Ui.text(this,
                "天气与空气质量数据由 Open-Meteo 提供（CC BY 4.0）。单位换算、图表与生活指数都在本机完成；离线演示数据由本机生成，不代表真实预报。",
                12.5f, Ui.TEXT_2, Ui.TF_REGULAR);
        note.setLineSpacing(dp(3), 1f);
        c.addView(note);
        TextView widgetNote = Ui.text(this, "桌面小组件：长按桌面空白处 → 小组件 → 天青天气 · 当前天气。", 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        widgetNote.setLineSpacing(dp(2), 1f);
        c.addView(widgetNote, Ui.match(this, 10, 0));

        LinearLayout buttons = Ui.linear(this, LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        TextView share = Ui.tonalButton(this, "分享天气", new View.OnClickListener() {
            @Override public void onClick(View v) { shareWeather(); }
        });
        buttons.addView(share);
        TextView link = Ui.textButton(this, "访问 Open-Meteo", Ui.PRIMARY, new View.OnClickListener() {
            @Override public void onClick(View v) { openSource(); }
        });
        buttons.addView(link, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
        c.addView(buttons, Ui.match(this, 10, 0));

        TextView version = Ui.text(this, "天青天气 1.0.1 · 本地缓存 10 分钟", 10.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        version.setGravity(Gravity.CENTER);
        c.addView(version, Ui.match(this, 12, 0));
        addCard(c);
    }

    private void shareWeather() {
        if (forecast == null) return;
        Model.Current cur = forecast.current;
        LocalDateTime now = TimeUtils.nowAt(forecast.utcOffsetSeconds);
        Model.Day day0 = forecast.daily.isEmpty() ? null : forecast.daily.get(0);
        StringBuilder sb = new StringBuilder();
        sb.append("【天青天气】").append(forecast.city.name).append(" ").append(TimeUtils.formatDateTimeCN(now)).append("\n");
        sb.append("当前 ").append(Units.tempWithUnit(cur.temperature, tempUnit)).append(" ").append(WeatherCodes.label(cur.weatherCode));
        if (!Double.isNaN(cur.apparentTemperature)) sb.append("，体感 ").append(Units.tempWithUnit(cur.apparentTemperature, tempUnit));
        sb.append("。");
        if (day0 != null) {
            sb.append("今日 ").append(Units.tempText(day0.temperatureMin, tempUnit)).append(" ~ ").append(Units.tempText(day0.temperatureMax, tempUnit))
                    .append("，降水概率 ").append(Units.percent(day0.precipitationProbabilityMax)).append("。");
        }
        sb.append("\n").append(WeatherInsights.heroSummary(forecast, tempUnit));
        sb.append("\n").append(WeatherInsights.precipSummary(forecast));
        if (forecast.air != null && !Double.isNaN(forecast.air.usAqi)) {
            sb.append("\n空气质量：").append(Units.aqiLevel(forecast.air.usAqi)).append("（AQI ").append(Math.round(forecast.air.usAqi)).append("）");
        }
        if (forecast.demo) sb.append("\n（离线演示数据，非实时）");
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

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
