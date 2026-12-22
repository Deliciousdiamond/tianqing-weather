package com.deliciousdiamond.tianqing;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** City management: favourites, live search (bundled + online), and device location. */
public final class CitiesActivity extends Activity {
    private static final int REQ_LOCATION = 2001;
    private static final int MAX_CITIES = 30;

    private android.widget.FrameLayout root;
    private LinearLayout topBar;
    private LinearLayout content;
    private LinearLayout searchCard;
    private LinearLayout resultsContainer;
    private LinearLayout resultsHolder;
    private LinearLayout defaultSections;
    private LinearLayout savedList;
    private EditText searchInput;
    private TextView resultStatus;
    private TextView savedCaption;
    private LinearLayout locateRow;
    private TextView locateStatus;
    private ProgressBar locateProgress;

    private WeatherRepository repo;
    private int backgroundColor;
    private Handler handler;
    private Runnable searchRunnable;
    private Runnable locateTimeout;
    private ExecutorService geocodePool;
    private LocationManager locationManager;
    private LocationListener locationListener;
    private int searchSeq;
    private int summaryGeneration;
    private String query = "";
    private boolean locating;
    private int tempUnit;
    private boolean offline;
    private Map<String, Model.Summary> summaries = new HashMap<>();
    private final Map<String, TextView> tempViews = new HashMap<>();
    private final Map<String, TextView> condViews = new HashMap<>();

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        backgroundColor = CityStore.getBackgroundColor(this);
        Ui.systemBars(this, backgroundColor);
        repo = WeatherRepository.get(this);
        handler = new Handler(Looper.getMainLooper());
        geocodePool = Executors.newSingleThreadExecutor();
        tempUnit = CityStore.getTempUnit(this);
        offline = CityStore.isOfflineMode(this);

        root = new android.widget.FrameLayout(this);
        root.setBackgroundColor(backgroundColor);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        root.addView(column, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildTopBar(column);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 32));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        column.addView(scroll, slp);

        buildContent();

        setContentView(root);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top = insets.getSystemWindowInsetTop();
                topBar.setPadding(Ui.dp(CitiesActivity.this, 8), top + Ui.dp(CitiesActivity.this, 8), Ui.dp(CitiesActivity.this, 12), Ui.dp(CitiesActivity.this, 8));
                content.setPadding(Ui.dp(CitiesActivity.this, 16), Ui.dp(CitiesActivity.this, 6), Ui.dp(CitiesActivity.this, 16), Ui.dp(CitiesActivity.this, 32) + insets.getSystemWindowInsetBottom());
                return insets;
            }
        });
        root.requestApplyInsets();
        renderSavedCities();
    }

    @Override protected void onResume() {
        super.onResume();
        int newBackground = CityStore.getBackgroundColor(this);
        if (newBackground != backgroundColor) {
            backgroundColor = newBackground;
            root.setBackgroundColor(backgroundColor);
            Ui.systemBars(this, backgroundColor);
        }
    }

    private void buildTopBar(LinearLayout column) {
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        ImageButton back = Ui.iconButton(this, R.drawable.ic_arrow_back, "返回");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        topBar.addView(back);
        TextView title = Ui.text(this, "城市管理", 22f, Ui.TEXT, Ui.TF_MEDIUM);
        topBar.addView(title, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
        column.addView(topBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.cardBackground(this));
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        return c;
    }

    private void addSection(View v, float bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, bottomDp);
        content.addView(v, lp);
    }

    private LinearLayout sectionHeader(String title, String caption) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.sectionTitle(this, title);
        t.setSingleLine(true);
        row.addView(t, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        if (caption != null) {
            TextView c = Ui.text(this, caption, 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
            c.setSingleLine(true);
            c.setEllipsize(TextUtils.TruncateAt.END);
            c.setMaxWidth(Ui.dp(this, 150));
            row.addView(c);
        }
        return row;
    }

    private void buildContent() {
        if (offline) {
            LinearLayout notice = new LinearLayout(this);
            notice.setOrientation(LinearLayout.HORIZONTAL);
            notice.setGravity(Gravity.CENTER_VERTICAL);
            notice.setBackground(Ui.stroke(this, 0xE64A3A16, 0x40FFE3A0, 22, 1));
            notice.setPadding(Ui.dp(this, 14), Ui.dp(this, 11), Ui.dp(this, 14), Ui.dp(this, 11));
            View dot = new View(this);
            dot.setBackground(Ui.oval(this, Ui.TERTIARY));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(this, 8), Ui.dp(this, 8));
            dlp.rightMargin = Ui.dp(this, 10);
            notice.addView(dot, dlp);
            TextView nt = Ui.text(this, "离线演示模式已开启：搜索仅使用内置城市库，天气为演示数据。", 12f, Ui.ON_TERTIARY_CONTAINER, Ui.TF_REGULAR);
            nt.setLineSpacing(Ui.dp(this, 2), 1f);
            notice.addView(nt, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
            addSection(notice, 12);
        }

        // current location
        locateRow = new LinearLayout(this);
        locateRow.setOrientation(LinearLayout.HORIZONTAL);
        locateRow.setGravity(Gravity.CENTER_VERTICAL);
        locateRow.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        locateRow.setBackground(Ui.rippleRound(Ui.cardBackground(this), 0x33FFFFFF, this, 28));
        locateRow.setClickable(true);
        locateRow.setFocusable(true);
        locateRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestLocation(); }
        });
        ImageView locIcon = new ImageView(this);
        locIcon.setImageResource(R.drawable.ic_my_location);
        locIcon.setColorFilter(Ui.ON_PRIMARY_CONTAINER);
        locIcon.setBackground(Ui.oval(this, Ui.PRIMARY_CONTAINER));
        locIcon.setPadding(Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9));
        locateRow.addView(locIcon, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
        LinearLayout locTexts = new LinearLayout(this);
        locTexts.setOrientation(LinearLayout.VERTICAL);
        locTexts.setPadding(Ui.dp(this, 12), 0, 0, 0);
        locTexts.addView(Ui.text(this, "使用当前位置", 15.5f, Ui.TEXT, Ui.TF_MEDIUM));
        locateStatus = Ui.text(this, "根据设备定位更新所在城市", 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        locateStatus.setSingleLine(true);
        locateStatus.setEllipsize(TextUtils.TruncateAt.END);
        locTexts.addView(locateStatus, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 0));
        locateRow.addView(locTexts, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
        locateProgress = new ProgressBar(this);
        locateProgress.setIndeterminate(true);
        locateProgress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Ui.PRIMARY));
        locateProgress.setVisibility(View.GONE);
        locateRow.addView(locateProgress, new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        addSection(locateRow, 12);

        // search
        searchCard = card();
        searchCard.addView(sectionHeader("添加城市", offline ? "内置城市库" : "中文 / 拼音 / 英文"), Ui.match(this, 0, 10));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Ui.pillStroke(this, 0x14FFFFFF, 0x26FFFFFF));
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 5), Ui.dp(this, 6), Ui.dp(this, 5));
        searchInput = new EditText(this);
        searchInput.setHint("搜索城市，如 杭州 / Tokyo");
        searchInput.setHintTextColor(Ui.TEXT_3);
        searchInput.setTextColor(Ui.TEXT);
        searchInput.setTextSize(14.5f);
        searchInput.setSingleLine(true);
        searchInput.setBackground(null);
        searchInput.setPadding(0, 0, 0, 0);
        searchInput.setIncludeFontPadding(false);
        searchInput.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        searchInput.setInputType(InputType.TYPE_CLASS_TEXT);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        searchInput.setContentDescription("搜索城市");
        bar.addView(searchInput, Ui.weight(this, 1f, Ui.dp(this, 46), 0, 0, 0, 0));
        ImageButton searchBtn = Ui.iconButton(this, R.drawable.ic_search, "搜索");
        searchBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { submitSearch(); }
        });
        bar.addView(searchBtn);
        searchCard.addView(bar, Ui.match(this, 0, 0));

        resultStatus = Ui.text(this, "", 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        resultStatus.setVisibility(View.GONE);
        searchCard.addView(resultStatus, Ui.match(this, 8, 0));

        resultsContainer = new LinearLayout(this);
        resultsContainer.setOrientation(LinearLayout.VERTICAL);
        // Slight top spacing inside the search card before results.
        resultsHolder = new LinearLayout(this);
        resultsHolder.setOrientation(LinearLayout.VERTICAL);
        resultsHolder.addView(resultsContainer, Ui.match(this, 8, 0));
        resultsHolder.setVisibility(View.GONE);
        searchCard.addView(resultsHolder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addSection(searchCard, 12);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { onQueryChanged(s == null ? "" : s.toString()); }
        });
        searchInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                    submitSearch();
                    return true;
                }
                return false;
            }
        });

        defaultSections = new LinearLayout(this);
        defaultSections.setOrientation(LinearLayout.VERTICAL);
        defaultSections.addView(buildSavedCard(), Ui.match(this, 0, 12));
        defaultSections.addView(buildPopularCard(), Ui.match(this, 0, 0));
        content.addView(defaultSections, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private LinearLayout buildSavedCard() {
        LinearLayout c = card();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Ui.sectionTitle(this, "我的城市");
        title.setSingleLine(true);
        row.addView(title, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        savedCaption = Ui.text(this, "0 / 30", 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
        row.addView(savedCaption);
        c.addView(row, Ui.match(this, 0, 10));
        savedList = new LinearLayout(this);
        savedList.setOrientation(LinearLayout.VERTICAL);
        c.addView(savedList, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return c;
    }

    private LinearLayout buildPopularCard() {
        LinearLayout c = card();
        c.addView(sectionHeader("热门城市", "点按添加"), Ui.match(this, 0, 8));
        FlowLayout flow = new FlowLayout(this);
        String[] names = {"北京", "上海", "广州", "深圳", "成都", "杭州", "重庆", "武汉", "西安", "南京", "长沙", "青岛", "厦门", "三亚",
                "哈尔滨", "乌鲁木齐", "拉萨", "香港", "台北", "东京", "首尔", "新加坡", "纽约", "伦敦", "巴黎", "悉尼"};
        Set<String> savedIds = new HashSet<>();
        for (Model.City x : CityStore.getCities(this)) savedIds.add(x.id);
        for (String name : names) {
            final Model.City city = CityDatabase.findByName(this, name);
            if (city == null) continue;
            TextView chip = Ui.chip(this, name, savedIds.contains(city.id));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { chooseCity(city); }
            });
            flow.addView(chip);
        }
        c.addView(flow, Ui.match(this, 0, 0));
        return c;
    }

    private void renderSavedCities() {
        List<Model.City> cities = CityStore.getCities(this);
        String selectedId = CityStore.getSelectedId(this);
        if (selectedId == null || selectedId.isEmpty()) {
            Model.City sel = CityStore.getSelected(this);
            selectedId = sel == null ? "" : sel.id;
        }
        if (savedCaption != null) savedCaption.setText(cities.size() + " / " + MAX_CITIES);
        if (savedList == null) return;
        savedList.removeAllViews();
        tempViews.clear();
        condViews.clear();
        summaryGeneration++;
        for (int i = 0; i < cities.size(); i++) {
            final Model.City city = cities.get(i);
            boolean selected = city.id.equals(selectedId);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10));
            GradientDrawable shape = Ui.stroke(this, selected ? 0x1AA6D8FF : 0x10FFFFFF, selected ? 0x66A6D8FF : 0x1AFFFFFF, 20, 1);
            row.setBackground(Ui.rippleRound(shape, 0x33FFFFFF, this, 20));
            row.setClickable(true);
            row.setFocusable(true);
            row.setContentDescription("切换到 " + city.name);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    CityStore.setSelectedId(CitiesActivity.this, city.id);
                    finish();
                }
            });

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            LinearLayout nameRow = new LinearLayout(this);
            nameRow.setOrientation(LinearLayout.HORIZONTAL);
            nameRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = Ui.text(this, city.name, 16f, Ui.TEXT, Ui.TF_MEDIUM);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            nameRow.addView(name, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
            if (selected) {
                TextView badge = Ui.text(this, "当前", 10f, Ui.ON_PRIMARY_CONTAINER, Ui.TF_MEDIUM);
                badge.setPadding(Ui.dp(this, 8), Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3));
                badge.setBackground(Ui.pill(this, Ui.PRIMARY_CONTAINER));
                nameRow.addView(badge, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
            }
            texts.addView(nameRow);
            TextView region = Ui.text(this, city.displayRegion(), 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
            region.setSingleLine(true);
            region.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(region, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 0));
            row.addView(texts, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));

            LinearLayout summary = new LinearLayout(this);
            summary.setOrientation(LinearLayout.VERTICAL);
            summary.setGravity(Gravity.END);
            Model.Summary sm = summaries.get(city.id);
            TextView temp = Ui.number(this, sm != null && sm.hasData ? Units.tempText(sm.temperature, tempUnit) : "--", 20f, Ui.TEXT, Ui.TF_MEDIUM);
            temp.setGravity(Gravity.END);
            temp.setSingleLine(true);
            summary.addView(temp);
            TextView cond = Ui.text(this, sm != null && sm.hasData ? sm.label : "点按查看天气", 11f, Ui.TEXT_3, Ui.TF_REGULAR);
            cond.setGravity(Gravity.END);
            cond.setSingleLine(true);
            summary.addView(cond, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 0));
            row.addView(summary, Ui.lp(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 2, 0));
            tempViews.put(city.id, temp);
            condViews.put(city.id, cond);

            ImageButton del = Ui.iconButton(this, R.drawable.ic_delete, "删除 " + city.name);
            del.setColorFilter(Ui.TEXT_3);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { deleteCity(city); }
            });
            row.addView(del);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < cities.size() - 1) rlp.bottomMargin = Ui.dp(this, 8);
            savedList.addView(row, rlp);
        }
        final List<Model.City> copy = new ArrayList<>(cities);
        final int gen = summaryGeneration;
        repo.loadSummaries(copy, new WeatherRepository.SummariesCallback() {
            @Override public void onDone(Map<String, Model.Summary> result) {
                if (gen != summaryGeneration || isFinishing() || isDestroyed()) return;
                summaries = result;
                for (Model.City city : copy) {
                    Model.Summary sm = result.get(city.id);
                    TextView temp = tempViews.get(city.id);
                    TextView cond = condViews.get(city.id);
                    if (temp != null) temp.setText(sm != null && sm.hasData ? Units.tempText(sm.temperature, tempUnit) : "--");
                    if (cond != null) cond.setText(sm != null && sm.hasData ? sm.label : "点按查看天气");
                }
            }
        });
    }

    private void deleteCity(Model.City city) {
        List<Model.City> cities = CityStore.getCities(this);
        if (cities.size() <= 1) {
            toast("至少保留一个城市");
            return;
        }
        CityStore.removeCity(this, city.id);
        summaries.remove(city.id);
        toast("已删除 " + city.name);
        renderSavedCities();
    }

    private void onQueryChanged(String q) {
        query = q == null ? "" : q.trim();
        if (searchRunnable != null) handler.removeCallbacks(searchRunnable);
        searchSeq++;
        final int seq = searchSeq;
        if (query.isEmpty()) {
            resultsHolder.setVisibility(View.GONE);
            resultStatus.setVisibility(View.GONE);
            resultsContainer.removeAllViews();
            defaultSections.setVisibility(View.VISIBLE);
            return;
        }
        defaultSections.setVisibility(View.GONE);
        List<Model.City> local = CityDatabase.search(this, query, 20);
        String status = local.isEmpty() ? (offline ? "" : "正在搜索…") : ("内置城市 · " + local.size() + " 个结果" + (offline ? "" : " · 正在在线搜索"));
        showSearchResults(local, status, null, true);
        if (offline) {
            if (local.isEmpty()) showSearchResults(local, "内置城市库中没有找到“" + query + "”。", "离线演示模式仅搜索内置城市库", false);
            return;
        }
        final String qq = query;
        searchRunnable = new Runnable() {
            @Override public void run() { runOnlineSearch(qq, seq); }
        };
        handler.postDelayed(searchRunnable, local.isEmpty() ? 120 : 420);
    }

    private void submitSearch() {
        String q = searchInput == null ? "" : searchInput.getText().toString().trim();
        if (q.isEmpty()) return;
        if (searchRunnable != null) handler.removeCallbacks(searchRunnable);
        searchSeq++;
        final int seq = searchSeq;
        query = q;
        defaultSections.setVisibility(View.GONE);
        List<Model.City> local = CityDatabase.search(this, q, 20);
        showSearchResults(local, "正在搜索…", null, true);
        if (offline) {
            if (local.isEmpty()) showSearchResults(local, "内置城市库中没有找到“" + q + "”。", "离线演示模式仅搜索内置城市库", false);
            return;
        }
        runOnlineSearch(q, seq);
    }

    private void runOnlineSearch(final String q, final int seq) {
        repo.searchCities(q, new WeatherRepository.SearchCallback() {
            @Override public void onResults(List<Model.City> results, String error) {
                if (seq != searchSeq || isFinishing() || isDestroyed() || !q.equals(query)) return;
                String status;
                if (error != null) status = results.isEmpty() ? error : error + " · 共 " + results.size() + " 个结果";
                else if (results.isEmpty()) status = "没有找到匹配的城市";
                else status = "共 " + results.size() + " 个结果";
                showSearchResults(results, status, error, false);
            }
        });
    }

    private void showSearchResults(List<Model.City> results, String status, String error, boolean showProgress) {
        resultsContainer.removeAllViews();
        resultsHolder.setVisibility(View.VISIBLE);
        if (status != null && !status.isEmpty()) {
            resultStatus.setText(error != null && results.isEmpty() ? "没有找到匹配的城市" : status);
            resultStatus.setVisibility(View.VISIBLE);
        } else {
            resultStatus.setVisibility(View.GONE);
        }
        if (results.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setBackground(Ui.stroke(this, 0x0DFFFFFF, 0x14FFFFFF, 18, 1));
            empty.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
            boolean searching = showProgress && error == null;
            TextView t = Ui.text(this, searching ? "正在搜索…" : (error != null ? "暂时无法搜索到结果" : "没有找到匹配的城市"), 13.5f, Ui.TEXT, Ui.TF_MEDIUM);
            empty.addView(t);
            String hint;
            if (searching) hint = "正在匹配内置城市库与在线结果，请稍候。";
            else if (offline) hint = "离线演示模式仅使用内置城市库，可以换个关键词试试。";
            else hint = "换个关键词，或试试城市英文名，如 London。";
            TextView h = Ui.text(this, hint, 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
            h.setLineSpacing(Ui.dp(this, 2), 1f);
            empty.addView(h, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));
            resultsContainer.addView(empty);
            return;
        }
        Set<String> savedIds = new HashSet<>();
        for (Model.City x : CityStore.getCities(this)) savedIds.add(x.id);
        int limit = Math.min(results.size(), 30);
        for (int i = 0; i < limit; i++) {
            final Model.City city = results.get(i);
            boolean saved = savedIds.contains(city.id);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 12), Ui.dp(this, 11), Ui.dp(this, 10), Ui.dp(this, 11));
            row.setBackground(Ui.rippleRound(Ui.stroke(this, 0x10FFFFFF, 0x1AFFFFFF, 18, 1), 0x33FFFFFF, this, 18));
            row.setClickable(true);
            row.setFocusable(true);
            row.setContentDescription((saved ? "选择 " : "添加 ") + city.name);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { chooseCity(city); }
            });
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView name = Ui.text(this, city.name, 15.5f, Ui.TEXT, Ui.TF_MEDIUM);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(name);
            String region = city.displayRegion();
            if (!city.nameEn.isEmpty() && !city.nameEn.equalsIgnoreCase(city.name) && !containsHan(city.nameEn)) {
                region = region.isEmpty() ? city.nameEn : region + " · " + city.nameEn;
            }
            if (region.isEmpty()) region = String.format(Locale.US, "%.2f°, %.2f°", city.lat, city.lon);
            TextView sub = Ui.text(this, region, 11.5f, Ui.TEXT_3, Ui.TF_REGULAR);
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(sub, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 0));
            row.addView(texts, Ui.weight(this, 1f, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
            ImageView action = new ImageView(this);
            action.setImageResource(saved ? R.drawable.ic_check : R.drawable.ic_add);
            action.setColorFilter(saved ? Ui.SUCCESS : Ui.PRIMARY);
            action.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(action, Ui.lp(this, Ui.dp(this, 22), Ui.dp(this, 22), 8, 0, 4, 0));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < limit - 1) rlp.bottomMargin = Ui.dp(this, 8);
            resultsContainer.addView(row, rlp);
        }
    }

    private static boolean containsHan(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x4E00 && ch <= 0x9FFF) return true;
        }
        return false;
    }

    private void chooseCity(Model.City city) {
        if (city == null) return;
        List<Model.City> current = CityStore.getCities(this);
        boolean exists = false;
        for (Model.City x : current) if (x.id.equals(city.id)) { exists = true; break; }
        if (!exists && current.size() >= MAX_CITIES) {
            toast("最多保存 " + MAX_CITIES + " 个城市");
            return;
        }
        Model.City saved = CityStore.addCity(this, city);
        if (saved == null) {
            toast("最多保存 " + MAX_CITIES + " 个城市");
            return;
        }
        CityStore.setSelectedId(this, saved.id);
        finish();
    }

    // ------------------------- location -------------------------

    private void requestLocation() {
        if (locating) return;
        boolean fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        startLocating();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_LOCATION) return;
        boolean granted = false;
        for (int r : grantResults) if (r == PackageManager.PERMISSION_GRANTED) { granted = true; break; }
        if (granted) startLocating();
        else {
            locating = false;
            setLocatingUi(false);
            locateStatus.setText("未获得定位权限，无法使用当前位置");
            toast("需要定位权限才能使用当前位置");
        }
    }

    private void setLocatingUi(boolean busy) {
        if (locateProgress != null) locateProgress.setVisibility(busy ? View.VISIBLE : View.GONE);
        if (locateRow != null) locateRow.setEnabled(!busy);
    }

    private void startLocating() {
        if (locating) return;
        locating = true;
        setLocatingUi(true);
        locateStatus.setText("正在确定位置…");
        try {
            locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (locationManager == null) { failLocating("系统定位服务不可用"); return; }
            Location best = null;
            long now = System.currentTimeMillis();
            for (String provider : locationManager.getProviders(true)) {
                try {
                    Location loc = locationManager.getLastKnownLocation(provider);
                    if (loc != null && now - loc.getTime() < 10 * 60 * 1000L && (best == null || loc.getTime() > best.getTime())) best = loc;
                } catch (SecurityException ignored) {}
            }
            if (best != null) {
                onLocationFound(best);
                return;
            }
            String provider = null;
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) provider = LocationManager.NETWORK_PROVIDER;
            if (provider == null && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) provider = LocationManager.GPS_PROVIDER;
            if (provider == null) { failLocating("请先开启系统定位服务"); return; }
            final String chosen = provider;
            locationListener = new LocationListener() {
                @Override public void onLocationChanged(Location location) { onLocationFound(location); }
                @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
                @Override public void onProviderEnabled(String provider) {}
                @Override public void onProviderDisabled(String provider) { failLocating("定位服务已关闭"); }
            };
            locationManager.requestSingleUpdate(chosen, locationListener, Looper.getMainLooper());
            locateTimeout = new Runnable() {
                @Override public void run() { failLocating("定位超时，请到开阔处或开启网络定位后重试"); }
            };
            handler.postDelayed(locateTimeout, 15000);
            if (LocationManager.NETWORK_PROVIDER.equals(chosen) && !locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locateStatus.setText("正在通过网络定位…");
            } else {
                locateStatus.setText("正在获取当前位置…");
            }
        } catch (SecurityException e) {
            failLocating("未获得定位权限");
        } catch (Exception e) {
            failLocating("暂时无法获取位置，请稍后重试");
        }
    }

    private void stopLocationUpdates() {
        if (locateTimeout != null) {
            handler.removeCallbacks(locateTimeout);
            locateTimeout = null;
        }
        if (locationManager != null && locationListener != null) {
            try { locationManager.removeUpdates(locationListener); } catch (Exception ignored) {}
        }
        locationListener = null;
    }

    private void failLocating(String message) {
        stopLocationUpdates();
        locating = false;
        setLocatingUi(false);
        if (locateStatus != null) locateStatus.setText(message);
        toast(message);
    }

    private void onLocationFound(final Location location) {
        if (location == null) { failLocating("无法获取当前位置"); return; }
        stopLocationUpdates();
        locateStatus.setText("已定位，正在解析城市名称…");
        final double lat = location.getLatitude();
        final double lon = location.getLongitude();
        geocodePool.execute(new Runnable() {
            @Override public void run() {
                String name = "当前位置", admin = "", country = String.format(Locale.US, "%.2f°, %.2f°", lat, lon), cc = "";
                try {
                    if (Geocoder.isPresent()) {
                        Geocoder geocoder = new Geocoder(CitiesActivity.this, Locale.getDefault());
                        List<Address> addresses = geocoder.getFromLocation(lat, lon, 1);
                        if (addresses != null && !addresses.isEmpty()) {
                            Address a = addresses.get(0);
                            String local = firstNonEmpty(a.getLocality(), a.getSubAdminArea(), a.getFeatureName(), a.getAdminArea());
                            if (local != null) {
                                if (local.length() > 2 && local.endsWith("市")) local = local.substring(0, local.length() - 1);
                                name = local;
                            }
                            admin = firstNonEmpty(a.getAdminArea(), a.getSubAdminArea(), "");
                            country = firstNonEmpty(a.getCountryName(), "");
                            cc = firstNonEmpty(a.getCountryCode(), "");
                            if (name.equals("当前位置") && country.isEmpty()) country = String.format(Locale.US, "%.2f°, %.2f°", lat, lon);
                        }
                    }
                } catch (Exception ignored) {}
                final Model.City city = new Model.City();
                city.id = "current";
                city.name = name;
                city.nameEn = "Current location";
                city.pinyin = "current location";
                city.admin = admin;
                city.country = country;
                city.countryCode = cc;
                city.timezone = TimeZone.getDefault().getID();
                city.lat = lat;
                city.lon = lon;
                final String finalName = name, finalAdmin = admin, finalCountry = country;
                handler.post(new Runnable() {
                    @Override public void run() {
                        if (isFinishing() || isDestroyed()) return;
                        locating = false;
                        setLocatingUi(false);
                        List<Model.City> cities = CityStore.getCities(CitiesActivity.this);
                        boolean exists = false;
                        for (Model.City x : cities) if ("current".equals(x.id)) exists = true;
                        if (!exists && cities.size() >= MAX_CITIES) {
                            locateStatus.setText("最多保存 " + MAX_CITIES + " 个城市，请先删除一个");
                            toast("最多保存 " + MAX_CITIES + " 个城市");
                            return;
                        }
                        Model.City saved = CityStore.addCity(CitiesActivity.this, city);
                        if (saved == null) {
                            locateStatus.setText("暂时无法保存当前位置");
                            return;
                        }
                        CityStore.setSelectedId(CitiesActivity.this, saved.id);
                        toast("已切换到 " + saved.name);
                        finish();
                    }
                });
            }
        });
    }

    private static String firstNonEmpty(String... values) {
        if (values == null) return null;
        for (String v : values) if (v != null && !v.trim().isEmpty()) return v.trim();
        return null;
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (handler != null) {
            if (searchRunnable != null) handler.removeCallbacks(searchRunnable);
            if (locateTimeout != null) handler.removeCallbacks(locateTimeout);
        }
        if (locationManager != null && locationListener != null) {
            try { locationManager.removeUpdates(locationListener); } catch (Exception ignored) {}
        }
        if (geocodePool != null) geocodePool.shutdownNow();
    }
}
