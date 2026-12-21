package com.deliciousdiamond.tianqing;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Plain data objects shared by the network layer, the demo generator and the UI. */
public final class Model {
    private Model() {}

    public static final class City {
        public String id = "";
        public String name = "";
        public String nameEn = "";
        public String pinyin = "";
        public String admin = "";
        public String country = "";
        public String countryCode = "";
        public String timezone = "";
        public double lat;
        public double lon;
        public long population;

        public String displayRegion() {
            String a = admin == null ? "" : admin.trim();
            String c = country == null ? "" : country.trim();
            if (!a.isEmpty() && !c.isEmpty() && !a.equals(c)) return a + " · " + c;
            if (!a.isEmpty()) return a;
            return c;
        }

        public City copy() {
            City x = new City();
            x.id = id; x.name = name; x.nameEn = nameEn; x.pinyin = pinyin;
            x.admin = admin; x.country = country; x.countryCode = countryCode;
            x.timezone = timezone; x.lat = lat; x.lon = lon; x.population = population;
            return x;
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("id", id); o.put("name", name); o.put("nameEn", nullable(nameEn));
                o.put("pinyin", nullable(pinyin)); o.put("admin", nullable(admin));
                o.put("country", nullable(country)); o.put("countryCode", nullable(countryCode));
                o.put("timezone", nullable(timezone)); o.put("lat", lat); o.put("lon", lon);
                o.put("population", population);
            } catch (JSONException ignored) {}
            return o;
        }

        public static City fromJson(JSONObject o) {
            if (o == null) return null;
            City x = new City();
            x.id = o.optString("id", "");
            x.name = o.optString("name", "");
            x.nameEn = o.optString("nameEn", "");
            x.pinyin = o.optString("pinyin", "");
            x.admin = o.optString("admin", "");
            x.country = o.optString("country", "");
            x.countryCode = o.optString("countryCode", "");
            x.timezone = o.optString("timezone", "");
            x.lat = o.optDouble("lat", 0);
            x.lon = o.optDouble("lon", 0);
            x.population = o.optLong("population", 0);
            if (x.nameEn.isEmpty()) x.nameEn = x.name;
            if (x.pinyin.isEmpty()) x.pinyin = x.nameEn.toLowerCase();
            return x;
        }

        private static String nullable(String s) { return s == null ? "" : s; }
    }

    public static final class Current {
        public String time = "";
        public double temperature = Double.NaN;
        public double apparentTemperature = Double.NaN;
        public double humidity = Double.NaN;
        public double precipitation = Double.NaN;
        public double rain = Double.NaN;
        public double showers = Double.NaN;
        public double snowfall = Double.NaN;
        public int weatherCode;
        public boolean isDay;
        public double cloudCover = Double.NaN;
        public double pressure = Double.NaN;
        public double windSpeed = Double.NaN;
        public double windDirection = Double.NaN;
        public double windGust = Double.NaN;
        public double uvIndex = Double.NaN;
        public double dewPoint = Double.NaN;
        public double visibility = Double.NaN;
        public double precipProbability = Double.NaN;
    }

    public static final class Minute {
        public String time = "";
        public double precipitation;
        public int weatherCode;
    }

    public static final class Hour {
        public String time = "";
        public double temperature = Double.NaN;
        public double apparentTemperature = Double.NaN;
        public double humidity = Double.NaN;
        public double dewPoint = Double.NaN;
        public double precipitationProbability = Double.NaN;
        public double precipitation = Double.NaN;
        public double rain = Double.NaN;
        public double showers = Double.NaN;
        public double snowfall = Double.NaN;
        public int weatherCode;
        public boolean isDay;
        public double cloudCover = Double.NaN;
        public double visibility = Double.NaN;
        public double windSpeed = Double.NaN;
        public double windDirection = Double.NaN;
        public double windGust = Double.NaN;
        public double uvIndex = Double.NaN;
        public double pressure = Double.NaN;
    }

    public static final class Day {
        public String date = "";
        public int weatherCode;
        public double temperatureMax = Double.NaN;
        public double temperatureMin = Double.NaN;
        public double apparentMax = Double.NaN;
        public double apparentMin = Double.NaN;
        public String sunrise = "";
        public String sunset = "";
        public double daylightSeconds = Double.NaN;
        public double sunshineSeconds = Double.NaN;
        public double uvIndexMax = Double.NaN;
        public double precipitationSum = Double.NaN;
        public double rainSum = Double.NaN;
        public double showersSum = Double.NaN;
        public double snowfallSum = Double.NaN;
        public double precipitationHours = Double.NaN;
        public double precipitationProbabilityMax = Double.NaN;
        public double windSpeedMax = Double.NaN;
        public double windGustMax = Double.NaN;
        public double windDirectionDominant = Double.NaN;
    }

    public static final class Air {
        public String time = "";
        public double usAqi = Double.NaN;
        public double europeanAqi = Double.NaN;
        public double pm25 = Double.NaN;
        public double pm10 = Double.NaN;
        public double ozone = Double.NaN;
        public double no2 = Double.NaN;
        public double so2 = Double.NaN;
        public double co = Double.NaN;
    }

    public static final class Forecast {
        public City city;
        public int utcOffsetSeconds;
        public String timezone = "";
        public long fetchedAt;
        public boolean fromCache;
        public boolean demo;
        public String issue = "";
        public Current current = new Current();
        public List<Minute> minutely = new ArrayList<>();
        public List<Hour> hourly = new ArrayList<>();
        public List<Day> daily = new ArrayList<>();
        public Air air;
    }

    public static final class Summary {
        public boolean hasData;
        public boolean demo;
        public double temperature = Double.NaN;
        public double high = Double.NaN;
        public double low = Double.NaN;
        public int weatherCode;
        public boolean isDay;
        public String label = "";
        public long fetchedAt;
    }
}
