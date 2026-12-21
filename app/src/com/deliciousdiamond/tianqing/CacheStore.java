package com.deliciousdiamond.tianqing;

import android.content.Context;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** Per-city JSON cache stored in the app's private files directory. */
public final class CacheStore {
    private CacheStore() {}

    public static final class Entry {
        public long savedAt;
        public String forecastJson;
        public String airJson;
    }

    private static File cacheFile(Context c, String cityId) {
        String safe = cityId == null ? "unknown" : cityId.replaceAll("[^A-Za-z0-9_-]", "_");
        return new File(c.getApplicationContext().getFilesDir(), "weather_" + safe + ".json");
    }

    public static synchronized void save(Context c, String cityId, String forecastJson, String airJson, long savedAt) {
        if (cityId == null || forecastJson == null) return;
        try {
            JSONObject wrapper = new JSONObject();
            wrapper.put("savedAt", savedAt);
            wrapper.put("forecast", new JSONObject(forecastJson));
            if (airJson != null) {
                try { wrapper.put("air", new JSONObject(airJson)); } catch (Exception ignored) {}
            }
            File target = cacheFile(c, cityId);
            File tmp = new File(target.getParentFile(), target.getName() + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            out.write(wrapper.toString().getBytes(StandardCharsets.UTF_8));
            out.flush();
            out.close();
            if (target.exists() && !target.delete()) { /* renameTo still replaces on most Linux kernels */ }
            if (!tmp.renameTo(target)) {
                // Last-resort non-atomic write.
                FileOutputStream fallback = new FileOutputStream(target);
                fallback.write(wrapper.toString().getBytes(StandardCharsets.UTF_8));
                fallback.close();
                tmp.delete();
            }
        } catch (Exception ignored) {}
    }

    public static synchronized Entry read(Context c, String cityId) {
        if (cityId == null) return null;
        File f = cacheFile(c, cityId);
        if (!f.exists()) return null;
        try {
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            JSONObject wrapper = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
            Entry e = new Entry();
            e.savedAt = wrapper.optLong("savedAt", f.lastModified());
            JSONObject forecast = wrapper.optJSONObject("forecast");
            if (forecast == null) return null;
            e.forecastJson = forecast.toString();
            JSONObject air = wrapper.optJSONObject("air");
            e.airJson = air == null ? null : air.toString();
            return e;
        } catch (Exception e) {
            return null;
        }
    }

    public static synchronized void delete(Context c, String cityId) {
        if (cityId == null) return;
        File f = cacheFile(c, cityId);
        if (f.exists()) f.delete();
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        if (tmp.exists()) tmp.delete();
    }

    public static long savedAt(Context c, String cityId) {
        Entry e = read(c, cityId);
        return e == null ? 0 : e.savedAt;
    }
}
