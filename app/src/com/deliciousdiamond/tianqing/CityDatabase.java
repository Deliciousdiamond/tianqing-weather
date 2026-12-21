package com.deliciousdiamond.tianqing;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Offline city snapshot bundled in res/raw/cities.json. */
public final class CityDatabase {
    private static List<Model.City> cached;

    private CityDatabase() {}

    public static synchronized List<Model.City> all(Context context) {
        if (cached != null) return cached;
        List<Model.City> list = new ArrayList<>();
        try {
            InputStream in = context.getResources().openRawResource(R.raw.cities);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            JSONObject root = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
            JSONArray cities = root.optJSONArray("cities");
            if (cities != null) {
                for (int i = 0; i < cities.length(); i++) {
                    Model.City c = Model.City.fromJson(cities.optJSONObject(i));
                    if (c != null && !c.name.isEmpty()) list.add(c);
                }
            }
        } catch (Exception ignored) {}
        cached = list;
        return cached;
    }

    public static Model.City findById(Context context, String id) {
        if (id == null) return null;
        for (Model.City c : all(context)) if (id.equals(c.id)) return c;
        return null;
    }

    public static Model.City findByName(Context context, String name) {
        if (name == null) return null;
        for (Model.City c : all(context)) if (name.equals(c.name)) return c;
        return null;
    }

    public static List<Model.City> search(Context context, String query, int limit) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return new ArrayList<>();
        String[] tokens = q.split("\\s+");
        List<Model.City> scored = new ArrayList<>();
        final List<Long> scores = new ArrayList<>();
        for (Model.City c : all(context)) {
            String name = safe(c.name).toLowerCase(Locale.ROOT);
            String nameEn = safe(c.nameEn).toLowerCase(Locale.ROOT);
            String pinyin = safe(c.pinyin).toLowerCase(Locale.ROOT);
            String admin = safe(c.admin).toLowerCase(Locale.ROOT);
            String country = safe(c.country).toLowerCase(Locale.ROOT);
            String hay = name + " " + nameEn + " " + pinyin + " " + admin + " " + country;
            boolean all = true;
            for (String t : tokens) if (!hay.contains(t)) { all = false; break; }
            if (!all) continue;
            long score;
            if (name.equals(q)) score = 1000;
            else if (name.startsWith(q)) score = 850;
            else if (nameEn.equals(q) || pinyin.equals(q)) score = 800;
            else if (nameEn.startsWith(q) || pinyin.startsWith(q)) score = 700;
            else if (name.contains(q)) score = 600;
            else if (nameEn.contains(q) || pinyin.contains(q)) score = 450;
            else if (admin.startsWith(q) || country.startsWith(q)) score = 300;
            else score = 200;
            // Prefer larger places when the textual match is similar, but Chinese cities first for Chinese queries.
            score += Math.min(150, (int) (Math.log10(Math.max(1, c.population)) * 12));
            if ("CN".equals(c.countryCode)) score += 20;
            scored.add(c);
            scores.add(score);
        }
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < scored.size(); i++) idx.add(i);
        Collections.sort(idx, new Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) {
                int cmp = Long.compare(scores.get(b), scores.get(a));
                if (cmp != 0) return cmp;
                return scored.get(a).name.compareTo(scored.get(b).name);
            }
        });
        List<Model.City> out = new ArrayList<>();
        for (int i = 0; i < idx.size() && out.size() < limit; i++) out.add(scored.get(idx.get(i)));
        return out;
    }

    private static String safe(String s) { return s == null ? "" : s; }
}
