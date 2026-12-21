package com.deliciousdiamond.tianqing;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Converts Open-Meteo JSON into the app model. Pure parsing, no Android dependencies. */
public final class ForecastParser {
    private ForecastParser() {}

    public static Model.Forecast parse(Model.City city, String forecastJson, String airJson, long fetchedAt, boolean demo) throws JSONException {
        JSONObject root = new JSONObject(forecastJson);
        Model.Forecast f = new Model.Forecast();
        f.city = city == null ? new Model.City() : city.copy();
        f.fetchedAt = fetchedAt;
        f.demo = demo;
        f.timezone = root.optString("timezone", f.city.timezone);
        f.utcOffsetSeconds = root.optInt("utc_offset_seconds", Integer.MIN_VALUE);
        if (f.utcOffsetSeconds == Integer.MIN_VALUE) f.utcOffsetSeconds = fallbackOffset(f.timezone);

        // hourly first, so missing "current" detail fields can be filled from the matching hour.
        JSONObject hourly = root.optJSONObject("hourly");
        if (hourly != null) {
            JSONArray times = hourly.optJSONArray("time");
            int n = times == null ? 0 : times.length();
            for (int i = 0; i < n; i++) {
                Model.Hour h = new Model.Hour();
                h.time = strAt(times, i);
                h.temperature = dAt(hourly, "temperature_2m", i);
                h.apparentTemperature = dAt(hourly, "apparent_temperature", i);
                h.humidity = dAt(hourly, "relative_humidity_2m", i);
                h.dewPoint = dAt(hourly, "dew_point_2m", i);
                h.precipitationProbability = dAt(hourly, "precipitation_probability", i);
                h.precipitation = dAt(hourly, "precipitation", i);
                h.rain = dAt(hourly, "rain", i);
                h.showers = dAt(hourly, "showers", i);
                h.snowfall = dAt(hourly, "snowfall", i);
                h.weatherCode = (int) dAt(hourly, "weather_code", i);
                h.isDay = boolAt(hourly, "is_day", i);
                h.cloudCover = dAt(hourly, "cloud_cover", i);
                h.visibility = dAt(hourly, "visibility", i);
                h.windSpeed = dAt(hourly, "wind_speed_10m", i);
                h.windDirection = dAt(hourly, "wind_direction_10m", i);
                h.windGust = dAt(hourly, "wind_gusts_10m", i);
                h.uvIndex = dAt(hourly, "uv_index", i);
                h.pressure = dAt(hourly, "pressure_msl", i);
                f.hourly.add(h);
            }
        }

        JSONObject cur = root.optJSONObject("current");
        if (cur != null) {
            Model.Current c = new Model.Current();
            c.time = cur.optString("time", "");
            c.temperature = d(cur, "temperature_2m");
            c.humidity = d(cur, "relative_humidity_2m");
            c.apparentTemperature = d(cur, "apparent_temperature");
            c.isDay = cur.optInt("is_day", 1) == 1;
            c.precipitation = d(cur, "precipitation");
            c.rain = d(cur, "rain");
            c.showers = d(cur, "showers");
            c.snowfall = d(cur, "snowfall");
            c.weatherCode = (int) d(cur, "weather_code");
            c.cloudCover = d(cur, "cloud_cover");
            c.pressure = d(cur, "pressure_msl");
            c.windSpeed = d(cur, "wind_speed_10m");
            c.windDirection = d(cur, "wind_direction_10m");
            c.windGust = d(cur, "wind_gusts_10m");
            f.current = c;
        }
        // Fill fields that the current block does not provide.
        if (f.current.time.isEmpty() && !f.hourly.isEmpty()) f.current.time = f.hourly.get(0).time;
        Model.Hour near = nearestHour(f.hourly, f.current.time);
        if (near != null) {
            if (Double.isNaN(f.current.temperature)) f.current.temperature = near.temperature;
            if (Double.isNaN(f.current.apparentTemperature)) f.current.apparentTemperature = near.apparentTemperature;
            if (Double.isNaN(f.current.humidity)) f.current.humidity = near.humidity;
            if (Double.isNaN(f.current.cloudCover)) f.current.cloudCover = near.cloudCover;
            if (Double.isNaN(f.current.pressure)) f.current.pressure = near.pressure;
            if (Double.isNaN(f.current.windSpeed)) f.current.windSpeed = near.windSpeed;
            if (Double.isNaN(f.current.windDirection)) f.current.windDirection = near.windDirection;
            if (Double.isNaN(f.current.windGust)) f.current.windGust = near.windGust;
            if (f.current.weatherCode == 0 && near.weatherCode != 0) f.current.weatherCode = near.weatherCode;
            f.current.uvIndex = near.uvIndex;
            f.current.visibility = near.visibility;
            f.current.dewPoint = near.dewPoint;
            f.current.precipProbability = near.precipitationProbability;
        }

        JSONObject daily = root.optJSONObject("daily");
        if (daily != null) {
            JSONArray times = daily.optJSONArray("time");
            int n = times == null ? 0 : times.length();
            for (int i = 0; i < n; i++) {
                Model.Day d = new Model.Day();
                d.date = strAt(times, i);
                d.weatherCode = (int) dAt(daily, "weather_code", i);
                d.temperatureMax = dAt(daily, "temperature_2m_max", i);
                d.temperatureMin = dAt(daily, "temperature_2m_min", i);
                d.apparentMax = dAt(daily, "apparent_temperature_max", i);
                d.apparentMin = dAt(daily, "apparent_temperature_min", i);
                d.sunrise = sAt(daily, "sunrise", i);
                d.sunset = sAt(daily, "sunset", i);
                d.daylightSeconds = dAt(daily, "daylight_duration", i);
                d.sunshineSeconds = dAt(daily, "sunshine_duration", i);
                d.uvIndexMax = dAt(daily, "uv_index_max", i);
                d.precipitationSum = dAt(daily, "precipitation_sum", i);
                d.rainSum = dAt(daily, "rain_sum", i);
                d.showersSum = dAt(daily, "showers_sum", i);
                d.snowfallSum = dAt(daily, "snowfall_sum", i);
                d.precipitationHours = dAt(daily, "precipitation_hours", i);
                d.precipitationProbabilityMax = dAt(daily, "precipitation_probability_max", i);
                d.windSpeedMax = dAt(daily, "wind_speed_10m_max", i);
                d.windGustMax = dAt(daily, "wind_gusts_10m_max", i);
                d.windDirectionDominant = dAt(daily, "wind_direction_10m_dominant", i);
                f.daily.add(d);
            }
        }

        JSONObject minutely = root.optJSONObject("minutely_15");
        if (minutely != null) {
            JSONArray times = minutely.optJSONArray("time");
            int n = times == null ? 0 : times.length();
            for (int i = 0; i < n; i++) {
                Model.Minute m = new Model.Minute();
                m.time = strAt(times, i);
                m.precipitation = dAt(minutely, "precipitation", i);
                m.weatherCode = (int) dAt(minutely, "weather_code", i);
                if (Double.isNaN(m.precipitation)) m.precipitation = 0;
                f.minutely.add(m);
            }
        }

        if (airJson != null && !airJson.trim().isEmpty()) {
            try { f.air = parseAir(airJson); } catch (Exception ignored) {}
        }

        if (f.current == null || Double.isNaN(f.current.temperature) || f.hourly.isEmpty() || f.daily.isEmpty()) {
            throw new JSONException("天气数据缺少关键字段");
        }
        return f;
    }

    private static int fallbackOffset(String timezone) {
        try { return java.time.ZoneId.of(timezone).getRules().getOffset(java.time.Instant.now()).getTotalSeconds(); }
        catch (Exception e) { return 0; }
    }

    public static Model.Air parseAir(String json) throws JSONException {
        if (json == null) return null;
        JSONObject root = new JSONObject(json);
        JSONObject cur = root.optJSONObject("current");
        if (cur == null) return null;
        Model.Air a = new Model.Air();
        a.time = cur.optString("time", "");
        a.usAqi = d(cur, "us_aqi");
        a.europeanAqi = d(cur, "european_aqi");
        a.pm25 = d(cur, "pm2_5");
        a.pm10 = d(cur, "pm10");
        a.ozone = d(cur, "ozone");
        a.no2 = d(cur, "nitrogen_dioxide");
        a.so2 = d(cur, "sulphur_dioxide");
        a.co = d(cur, "carbon_monoxide");
        if (Double.isNaN(a.usAqi)) {
            if (!Double.isNaN(a.pm25) || !Double.isNaN(a.pm10)) return a;
            return null;
        }
        return a;
    }

    private static Model.Hour nearestHour(List<Model.Hour> hours, String currentTime) {
        if (hours == null || hours.isEmpty()) return null;
        String target = currentTime == null ? "" : currentTime;
        if (target.length() >= 13) target = target.substring(0, 13) + ":00";
        for (Model.Hour h : hours) if (h.time.equals(target)) return h;
        for (Model.Hour h : hours) if (h.time.compareTo(target) >= 0) return h;
        return hours.get(0);
    }

    private static double d(JSONObject o, String key) {
        if (o == null || !o.has(key) || o.isNull(key)) return Double.NaN;
        return o.optDouble(key, Double.NaN);
    }

    private static double dAt(JSONObject o, String key, int i) {
        JSONArray a = o.optJSONArray(key);
        if (a == null || i < 0 || i >= a.length() || a.isNull(i)) return Double.NaN;
        return a.optDouble(i, Double.NaN);
    }

    private static String strAt(JSONArray a, int i) {
        if (a == null || i < 0 || i >= a.length() || a.isNull(i)) return "";
        return a.optString(i, "");
    }

    private static String sAt(JSONObject o, String key, int i) {
        JSONArray a = o.optJSONArray(key);
        return strAt(a, i);
    }

    private static boolean boolAt(JSONObject o, String key, int i) {
        JSONArray a = o.optJSONArray(key);
        if (a == null || i < 0 || i >= a.length() || a.isNull(i)) return true;
        return a.optInt(i, 1) == 1;
    }
}
