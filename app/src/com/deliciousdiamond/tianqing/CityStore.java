package com.deliciousdiamond.tianqing;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/** Persistent favourites, selected city and user display preferences. */
public final class CityStore {
    public static final int DEFAULT_BACKGROUND = 0xFF080E17;

    private static final String PREFS = "tianqing_prefs";
    private static final String K_CITIES = "cities";
    private static final String K_SELECTED = "selected_id";
    private static final String K_TEMP = "temp_unit";
    private static final String K_WIND = "wind_unit";
    private static final String K_OFFLINE = "offline_mode";
    private static final String K_BACKGROUND = "background_color";
    private static final String K_NOTIFY = "notify_enabled";
    private static final String K_NOTIFY_HOUR = "notify_hour";
    private static final String K_NOTIFY_MIN = "notify_min";
    private static final String K_NOTIFY_CHANNEL = "notify_channel_created";

    private CityStore() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<Model.City> getCities(Context c) {
        String raw = sp(c).getString(K_CITIES, null);
        List<Model.City> list = new ArrayList<>();
        if (raw != null) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    Model.City city = Model.City.fromJson(arr.optJSONObject(i));
                    if (city != null && !city.id.isEmpty() && !city.name.isEmpty()) {
                        boolean dup = false;
                        for (Model.City x : list) if (x.id.equals(city.id)) { dup = true; break; }
                        if (!dup) list.add(city);
                    }
                }
            } catch (JSONException ignored) {}
        }
        if (list.isEmpty()) {
            list = seed(c);
            saveCities(c, list);
        }
        return list;
    }

    private static List<Model.City> seed(Context c) {
        List<Model.City> list = new ArrayList<>();
        String[] names = {"北京", "上海", "广州", "深圳", "成都"};
        for (String n : names) {
            Model.City city = CityDatabase.findByName(c, n);
            if (city != null) list.add(city.copy());
        }
        if (list.isEmpty()) {
            // Absolute fallback so the app is never empty even if the bundled snapshot is missing.
            Model.City bj = new Model.City();
            bj.id = "g1816670"; bj.name = "北京"; bj.nameEn = "Beijing"; bj.pinyin = "beijing";
            bj.admin = "北京市"; bj.country = "中国"; bj.countryCode = "CN"; bj.timezone = "Asia/Shanghai";
            bj.lat = 39.9075; bj.lon = 116.39723; list.add(bj);
        }
        return list;
    }

    public static void saveCities(Context c, List<Model.City> cities) {
        JSONArray arr = new JSONArray();
        for (Model.City city : cities) arr.put(city.toJson());
        sp(c).edit().putString(K_CITIES, arr.toString()).apply();
    }

    public static String getSelectedId(Context c) {
        return sp(c).getString(K_SELECTED, "");
    }

    public static void setSelectedId(Context c, String id) {
        sp(c).edit().putString(K_SELECTED, id).apply();
    }

    public static Model.City getSelected(Context c) {
        List<Model.City> list = getCities(c);
        String id = getSelectedId(c);
        for (Model.City x : list) if (x.id.equals(id)) return x;
        if (list.isEmpty()) return null;
        setSelectedId(c, list.get(0).id);
        return list.get(0);
    }

    public static Model.City addCity(Context c, Model.City city) {
        if (city == null) return null;
        List<Model.City> list = getCities(c);
        Model.City existing = null;
        for (Model.City x : list) {
            if (x.id.equals(city.id) || samePlace(x, city)) { existing = x; break; }
        }
        if (existing == null) {
            if (list.size() >= 30) return null;
            list.add(city.copy());
            saveCities(c, list);
            return city;
        }
        // Refresh coordinates / display data in case a saved location moved or names improved.
        existing.lat = city.lat; existing.lon = city.lon; existing.name = city.name;
        existing.admin = city.admin; existing.country = city.country; existing.countryCode = city.countryCode;
        existing.timezone = city.timezone; existing.nameEn = city.nameEn; existing.pinyin = city.pinyin;
        saveCities(c, list);
        return existing;
    }

    private static boolean samePlace(Model.City a, Model.City b) {
        if (a == null || b == null) return false;
        if (a.id.equals(b.id)) return true;
        if ("current".equals(a.id) || "current".equals(b.id)) return false;
        double dLat = Math.abs(a.lat - b.lat), dLon = Math.abs(a.lon - b.lon);
        return dLat < 0.08 && dLon < 0.08 && a.name.equalsIgnoreCase(b.name);
    }

    public static void removeCity(Context c, String id) {
        List<Model.City> list = getCities(c);
        Model.City removed = null;
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id.equals(id)) { removed = list.remove(i); break; }
        }
        saveCities(c, list);
        if (id.equals(getSelectedId(c)) && !list.isEmpty()) setSelectedId(c, list.get(0).id);
        if (removed != null) CacheStore.delete(c, removed.id);
    }

    public static void updateCity(Context c, Model.City updated) {
        if (updated == null) return;
        List<Model.City> list = getCities(c);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(updated.id)) { list.set(i, updated); saveCities(c, list); return; }
        }
    }

    public static int getTempUnit(Context c) { return sp(c).getInt(K_TEMP, Units.TEMP_C); }
    public static void setTempUnit(Context c, int v) { sp(c).edit().putInt(K_TEMP, v).apply(); }
    public static int getWindUnit(Context c) { return sp(c).getInt(K_WIND, Units.WIND_KMH); }
    public static void setWindUnit(Context c, int v) { sp(c).edit().putInt(K_WIND, v).apply(); }
    public static boolean isOfflineMode(Context c) { return sp(c).getBoolean(K_OFFLINE, false); }
    public static void setOfflineMode(Context c, boolean v) { sp(c).edit().putBoolean(K_OFFLINE, v).apply(); }
    public static int getBackgroundColor(Context c) {
        int color = sp(c).getInt(K_BACKGROUND, DEFAULT_BACKGROUND);
        return 0xFF000000 | (color & 0x00FFFFFF);
    }
    public static void setBackgroundColor(Context c, int color) {
        sp(c).edit().putInt(K_BACKGROUND, 0xFF000000 | (color & 0x00FFFFFF)).apply();
    }
    public static boolean isNotifyEnabled(Context c) { return sp(c).getBoolean(K_NOTIFY, false); }
    public static void setNotifyEnabled(Context c, boolean v) { sp(c).edit().putBoolean(K_NOTIFY, v).apply(); }
    public static int getNotifyHour(Context c) { return sp(c).getInt(K_NOTIFY_HOUR, 7); }
    public static int getNotifyMinute(Context c) { return sp(c).getInt(K_NOTIFY_MIN, 30); }
    public static void setNotifyTime(Context c, int hour, int minute) {
        sp(c).edit().putInt(K_NOTIFY_HOUR, hour).putInt(K_NOTIFY_MIN, minute).apply();
    }
    public static boolean hasNotifyChannel(Context c) { return sp(c).getBoolean(K_NOTIFY_CHANNEL, false); }
    public static void setNotifyChannel(Context c) { sp(c).edit().putBoolean(K_NOTIFY_CHANNEL, true).apply(); }
}
