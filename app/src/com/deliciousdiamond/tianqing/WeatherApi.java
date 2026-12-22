package com.deliciousdiamond.tianqing;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

/** Thin HTTPS client for the keyless Open-Meteo forecast, air-quality and geocoding services. */
public final class WeatherApi {
    private static final String UA = "TianQingWeather/1.0.2 (Android; https://github.com/Deliciousdiamond/tianqing-weather)";
    private static final int MAX_BYTES = 4 * 1024 * 1024;

    private WeatherApi() {}

    public static String fetchForecast(Model.City city) throws IOException {
        String url = "https://api.open-meteo.com/v1/forecast"
                + "?latitude=" + coord(city.lat) + "&longitude=" + coord(city.lon)
                + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,rain,showers,snowfall,weather_code,cloud_cover,pressure_msl,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m"
                + "&minutely_15=precipitation,rain,snowfall,weather_code"
                + "&hourly=temperature_2m,relative_humidity_2m,apparent_temperature,dew_point_2m,precipitation_probability,precipitation,rain,showers,snowfall,weather_code,cloud_cover,visibility,wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index,is_day,pressure_msl"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,apparent_temperature_max,apparent_temperature_min,sunrise,sunset,daylight_duration,sunshine_duration,uv_index_max,precipitation_sum,rain_sum,showers_sum,snowfall_sum,precipitation_hours,precipitation_probability_max,wind_speed_10m_max,wind_gusts_10m_max,wind_direction_10m_dominant"
                + "&timezone=auto&forecast_days=16&forecast_minutely_15=12";
        return get(url, 11000, 18000);
    }

    public static String fetchAir(Model.City city) throws IOException {
        String url = "https://air-quality-api.open-meteo.com/v1/air-quality"
                + "?latitude=" + coord(city.lat) + "&longitude=" + coord(city.lon)
                + "&current=us_aqi,european_aqi,pm2_5,pm10,ozone,nitrogen_dioxide,sulphur_dioxide,carbon_monoxide&timezone=auto";
        return get(url, 8000, 12000);
    }

    private static String coord(double v) {
        return String.format(Locale.US, "%.4f", v);
    }

    public static List<Model.City> searchOnline(String query) throws IOException {
        if (query == null) return new ArrayList<>();
        String q = query.trim();
        if (q.isEmpty()) return new ArrayList<>();
        boolean han = containsHan(q);
        String lang = han ? "zh" : "en";
        List<Model.City> out = searchOnce(q, lang);
        if (out.isEmpty() && han && !q.endsWith("市")) {
            out = searchOnce(q + "市", lang);
        }
        if (out.isEmpty() && han && q.length() > 2) {
            // Helpful for a typo such as "北京市市" or a pasted suffix.
            String trimmed = q.endsWith("市") ? q.substring(0, q.length() - 1) : q;
            if (!trimmed.equals(q)) out = searchOnce(trimmed, lang);
        }
        return out;
    }

    private static List<Model.City> searchOnce(String query, String lang) throws IOException {
        String url = "https://geocoding-api.open-meteo.com/v1/search?name=" + enc(query)
                + "&count=20&language=" + lang + "&format=json";
        String json = get(url, 9000, 12000);
        List<Model.City> out = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("results");
            if (arr == null) return out;
            boolean zh = "zh".equals(lang);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String feat = o.optString("feature_code", "");
                if (!feat.isEmpty() && (!feat.startsWith("PPL") || feat.startsWith("PPLX"))) continue;
                long gid = o.optLong("id", 0);
                if (gid == 0) continue;
                String name = o.optString("name", "");
                if (name.isEmpty()) continue;
                String low = name.toLowerCase(Locale.ROOT);
                if (low.contains("airport") || low.contains("heliport") || name.contains("机场")) continue;
                if (zh && name.length() > 2 && name.endsWith("市")) name = name.substring(0, name.length() - 1);
                Model.City c = new Model.City();
                c.id = "g" + gid;
                c.name = name;
                c.nameEn = zh ? name : o.optString("name", name);
                c.pinyin = zh ? "" : c.nameEn.toLowerCase(Locale.ROOT).replace(" ", "");
                c.admin = o.optString("admin1", "");
                c.country = o.optString("country", "");
                c.countryCode = o.optString("country_code", "");
                c.timezone = o.optString("timezone", "");
                c.lat = o.optDouble("latitude", 0);
                c.lon = o.optDouble("longitude", 0);
                c.population = o.optLong("population", 0);
                boolean dup = false;
                for (Model.City x : out) if (x.id.equals(c.id)) { dup = true; break; }
                if (!dup) out.add(c);
            }
        } catch (Exception e) {
            throw new IOException("城市搜索数据解析失败", e);
        }
        return out;
    }

    private static boolean containsHan(String s) {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x4E00 && ch <= 0x9FFF) return true;
        }
        return false;
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s, StandardCharsets.UTF_8.name()).replace("+", "%20"); }
        catch (Exception e) { return s; }
    }

    private static String get(String urlText, int connectMs, int readMs) throws IOException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlText);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setUseCaches(false);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Accept-Encoding", "gzip");
            int code = conn.getResponseCode();
            InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            if (stream == null) throw new IOException("HTTP " + code);
            String encoding = conn.getContentEncoding();
            if (encoding != null && encoding.toLowerCase(Locale.ROOT).contains("gzip")) {
                stream = new GZIPInputStream(stream);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = stream.read(buf)) > 0) {
                if (out.size() + n > MAX_BYTES) throw new IOException("响应数据过大");
                out.write(buf, 0, n);
            }
            stream.close();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("网络请求失败：" + e.getClass().getSimpleName(), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
