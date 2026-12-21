package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Orchestrates live fetches, per-city caching, offline demo fallback and city search. */
public final class WeatherRepository {
    private static final long FRESH_MS = 10 * 60 * 1000L;
    private static volatile WeatherRepository instance;

    private final Context app;
    private final ExecutorService pool = Executors.newFixedThreadPool(3);
    private final Handler main = new Handler(Looper.getMainLooper());

    public interface Callback { void onResult(Model.Forecast forecast, String notice); }
    public interface SearchCallback { void onResults(List<Model.City> results, String error); }
    public interface SummariesCallback { void onDone(Map<String, Model.Summary> summaries); }

    private WeatherRepository(Context c) {
        app = c.getApplicationContext();
    }

    public static WeatherRepository get(Context c) {
        if (instance == null) {
            synchronized (WeatherRepository.class) {
                if (instance == null) instance = new WeatherRepository(c);
            }
        }
        return instance;
    }

    public void load(final Model.City city, final boolean force, final Callback cb) {
        if (city == null) return;
        final Model.City cityCopy = city.copy();
        pool.execute(new Runnable() {
            @Override public void run() {
                final Model.Forecast forecast;
                final String notice;
                boolean offline = CityStore.isOfflineMode(app);
                if (offline) {
                    Model.Forecast demo = DemoWeatherGenerator.generate(cityCopy);
                    forecast = demo;
                    notice = "离线演示模式 · 数据非实时";
                } else {
                    CacheStore.Entry cached = CacheStore.read(app, cityCopy.id);
                    Model.Forecast result = null;
                    String msg = "";
                    if (!force && cached != null && System.currentTimeMillis() - cached.savedAt < FRESH_MS) {
                        try {
                            result = ForecastParser.parse(cityCopy, cached.forecastJson, cached.airJson, cached.savedAt, false);
                            result.fromCache = true;
                        } catch (Exception ignored) { result = null; }
                    }
                    if (result == null) {
                        try {
                            String forecastJson = WeatherApi.fetchForecast(cityCopy);
                            String airJson = null;
                            try { airJson = WeatherApi.fetchAir(cityCopy); } catch (Exception ignored) {}
                            long now = System.currentTimeMillis();
                            result = ForecastParser.parse(cityCopy, forecastJson, airJson, now, false);
                            result.issue = "";
                            CacheStore.save(app, cityCopy.id, forecastJson, airJson, now);
                        } catch (Exception e) {
                            if (cached != null) {
                                try {
                                    result = ForecastParser.parse(cityCopy, cached.forecastJson, cached.airJson, cached.savedAt, false);
                                    result.fromCache = true;
                                    msg = "网络不可用，显示上次缓存";
                                } catch (Exception ignored) { result = null; }
                            }
                            if (result == null) {
                                result = DemoWeatherGenerator.generate(cityCopy);
                                result.demo = true;
                                result.issue = "离线演示数据（非实时）";
                                msg = "网络不可用，已切换为离线演示数据";
                            }
                        }
                    }
                    forecast = result;
                    notice = msg;
                }
                main.post(new Runnable() {
                    @Override public void run() { cb.onResult(forecast, notice); }
                });
            }
        });
    }

    public void searchCities(final String query, final SearchCallback cb) {
        final String q = query == null ? "" : query.trim();
        pool.execute(new Runnable() {
            @Override public void run() {
                final List<Model.City> merged = new ArrayList<>();
                List<Model.City> local = CityDatabase.search(app, q, 20);
                merged.addAll(local);
                final String[] error = {null};
                if (!CityStore.isOfflineMode(app) && !q.isEmpty()) {
                    try {
                        List<Model.City> online = WeatherApi.searchOnline(q);
                        for (Model.City c : online) {
                            boolean dup = false;
                            for (Model.City x : merged) {
                                if (x.id.equals(c.id) || (x.name.equalsIgnoreCase(c.name) && sameCoord(x, c))) { dup = true; break; }
                            }
                            if (!dup) merged.add(c);
                        }
                    } catch (Exception e) {
                        error[0] = "在线搜索暂不可用，已显示内置城市";
                    }
                }
                main.post(new Runnable() {
                    @Override public void run() { cb.onResults(merged, error[0]); }
                });
            }
        });
    }

    private static boolean sameCoord(Model.City a, Model.City b) {
        return Math.abs(a.lat - b.lat) < 0.05 && Math.abs(a.lon - b.lon) < 0.05;
    }

    /** Synchronous read used by the city list, widget and notification receiver. */
    public Model.Forecast loadLocalOnly(Model.City city, boolean offline) {
        if (city == null) return null;
        if (offline) return DemoWeatherGenerator.generate(city);
        CacheStore.Entry cached = CacheStore.read(app, city.id);
        if (cached == null) return null;
        try {
            Model.Forecast f = ForecastParser.parse(city, cached.forecastJson, cached.airJson, cached.savedAt, false);
            f.fromCache = true;
            return f;
        } catch (Exception e) {
            return null;
        }
    }

    public void loadSummaries(final List<Model.City> cities, final SummariesCallback cb) {
        final List<Model.City> copy = new ArrayList<>(cities);
        pool.execute(new Runnable() {
            @Override public void run() {
                final Map<String, Model.Summary> map = new HashMap<>();
                boolean offline = CityStore.isOfflineMode(app);
                for (Model.City city : copy) {
                    Model.Forecast f = loadLocalOnly(city, offline);
                    if (f == null) continue;
                    map.put(city.id, summarize(f));
                }
                main.post(new Runnable() {
                    @Override public void run() { cb.onDone(map); }
                });
            }
        });
    }

    public static Model.Summary summarize(Model.Forecast f) {
        Model.Summary s = new Model.Summary();
        if (f == null || f.current == null || Double.isNaN(f.current.temperature)) return s;
        s.hasData = true;
        s.demo = f.demo;
        s.temperature = f.current.temperature;
        s.weatherCode = f.current.weatherCode;
        s.isDay = f.current.isDay;
        s.label = WeatherCodes.label(f.current.weatherCode);
        s.fetchedAt = f.fetchedAt;
        if (!f.daily.isEmpty()) {
            s.high = f.daily.get(0).temperatureMax;
            s.low = f.daily.get(0).temperatureMin;
        }
        return s;
    }

    public Model.Summary loadSummaryBlocking(Model.City city, boolean offline) {
        return summarize(loadLocalOnly(city, offline));
    }
}
