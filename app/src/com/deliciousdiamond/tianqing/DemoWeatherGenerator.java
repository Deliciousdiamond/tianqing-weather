package com.deliciousdiamond.tianqing;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Deterministic on-device demo forecast used when the user chooses offline mode or when there is
 * no cache and the network is unavailable. It is labelled clearly in the UI and is never presented
 * as live data. Values follow latitude, season and time of day so the sample looks plausible.
 */
public final class DemoWeatherGenerator {
    private DemoWeatherGenerator() {}

    private static final DateTimeFormatter ISO_MIN = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static Model.Forecast generate(Model.City city) {
        if (city == null) city = new Model.City();
        ZoneId zone = resolveZone(city);
        Instant nowInstant = Instant.now();
        ZoneOffset offset = zone.getRules().getOffset(nowInstant);
        LocalDateTime now = LocalDateTime.now(zone).withSecond(0).withNano(0);
        LocalDate today = now.toLocalDate();
        long seedBase = seed(city);

        Model.Forecast f = new Model.Forecast();
        f.city = city.copy();
        f.utcOffsetSeconds = offset.getTotalSeconds();
        f.timezone = zone.getId();
        f.fetchedAt = System.currentTimeMillis();
        f.demo = true;
        f.issue = "离线演示数据（非实时）";

        double latAbs = Math.abs(city.lat);
        double annualMean = 27.0 - 0.30 * latAbs;
        double seasonalAmp = 3.0 + 0.19 * latAbs;
        int peakDay = city.lat >= 0 ? 200 : 20;

        // ---------------- daily + hourly ----------------
        List<Model.Hour> allHours = new ArrayList<>();
        for (int dayIdx = 0; dayIdx < 16; dayIdx++) {
            LocalDate date = today.plusDays(dayIdx);
            int doy = date.getDayOfYear();
            double seasonal = seasonalAmp * Math.cos(2 * Math.PI * (doy - peakDay) / 365.25);
            Random rnd = new Random(seedBase + date.toEpochDay() * 7919L);
            double anomaly = (rnd.nextDouble() - 0.5) * 4.6;
            double mean = annualMean + seasonal + anomaly;
            double diurnal = 6.0 + 2.4 * rnd.nextDouble() + latAbs * 0.035;
            boolean likelySnow = mean + diurnal * 0.5 < 1.5;
            double roll = rnd.nextDouble();
            int code;
            if (roll < 0.25) code = 0;
            else if (roll < 0.40) code = 1;
            else if (roll < 0.55) code = 2;
            else if (roll < 0.67) code = 3;
            else if (roll < 0.77) code = likelySnow ? 71 : 61;
            else if (roll < 0.85) code = likelySnow ? 73 : 63;
            else if (roll < 0.91) code = likelySnow ? 85 : 80;
            else if (roll < 0.96) code = likelySnow ? 75 : 65;
            else code = likelySnow ? 86 : (doy > 100 && doy < 280 ? 95 : 82);
            boolean precip = WeatherCodes.hasPrecipitation(code);
            boolean snow = WeatherCodes.isSnow(code);
            boolean thunder = WeatherCodes.isThunder(code);
            if (precip) mean -= 1.2;

            // Approximate daylight from solar declination (local solar noon assumed at 12:00).
            double declDeg = 23.44 * Math.sin(2 * Math.PI * (284 + doy) / 365.0);
            double latRad = Math.toRadians(Math.max(-66.0, Math.min(66.0, city.lat)));
            double declRad = Math.toRadians(declDeg);
            double cosH = -Math.tan(latRad) * Math.tan(declRad);
            double dayLenHours;
            if (cosH <= -1) dayLenHours = 24;
            else if (cosH >= 1) dayLenHours = 0;
            else dayLenHours = 24.0 * Math.acos(cosH) / Math.PI;
            double sunriseHour = 12.0 - dayLenHours / 2.0;
            double sunsetHour = 12.0 + dayLenHours / 2.0;

            double cloudBase;
            if (code == 0) cloudBase = 8;
            else if (code == 1) cloudBase = 36;
            else if (code == 2) cloudBase = 64;
            else if (code == 3) cloudBase = 92;
            else if (snow) cloudBase = 90;
            else if (thunder) cloudBase = 96;
            else cloudBase = 94;
            double humidityBase = precip ? 78 : (code == 3 ? 68 : 52);
            double windBase = 5.5 + rnd.nextDouble() * 11.0 + (thunder ? 8 : precip ? 3 : 0);
            double windDir = rnd.nextDouble() * 360.0;
            double dailyProbBase = precip ? 55 + rnd.nextDouble() * 35 : (code == 3 ? 15 + rnd.nextDouble() * 20 : 4 + rnd.nextDouble() * 12);
            double dailyPressure = 1012 + (rnd.nextDouble() - 0.5) * 14;
            double clearUv = Math.max(0, (90.0 - Math.abs(city.lat - declDeg)) / 9.2);
            double cloudFactor = code == 0 ? 1.0 : code == 1 ? 0.84 : code == 2 ? 0.58 : code == 3 ? 0.34 : 0.28;
            double uvMax = Math.max(0.4, Math.min(11.0, clearUv * cloudFactor));
            double diurnalAfter = diurnal * (code == 0 ? 1.0 : code == 1 || code == 2 ? 0.9 : 0.72);

            Model.Day d = new Model.Day();
            d.date = date.format(ISO_DATE);
            d.weatherCode = code;
            d.sunrise = date + "T" + clock(sunriseHour * 60.0);
            d.sunset = date + "T" + clock(sunsetHour * 60.0);
            d.daylightSeconds = dayLenHours * 3600.0;
            d.sunshineSeconds = dayLenHours * 3600.0 * (code == 0 ? 0.9 : code == 1 ? 0.6 : code == 2 ? 0.3 : code == 3 ? 0.1 : 0.08);
            d.uvIndexMax = uvMax;

            double tMax = -1e9, tMin = 1e9;
            double precipSum = 0, rainSum = 0, showersSum = 0, snowSum = 0, precipHours = 0;
            double windMax = 0, gustMax = 0, humidityMax = 0, probMax = 0;
            double tMaxApp = -1e9, tMinApp = 1e9;
            Random hr = new Random(seedBase + date.toEpochDay() * 31L + 977L);
            for (int hour = 0; hour < 24; hour++) {
                double phase = Math.cos(2 * Math.PI * (hour - 15) / 24.0);
                double temp = mean + (diurnalAfter / 2.0) * phase + (hr.nextDouble() - 0.5) * 0.7;
                boolean isDay = dayLenHours > 0 && hour + 0.5 >= sunriseHour && hour + 0.5 < sunsetHour;
                double cloud = clamp(cloudBase + (hr.nextDouble() - 0.5) * 16, 0, 100);
                double humidity = clamp(humidityBase - 12 * phase + (hr.nextDouble() - 0.5) * 8, 18, 99);
                if (precip && humidity < 62) humidity = 62 + hr.nextDouble() * 20;
                double wind = clamp(windBase * (0.78 + 0.28 * Math.sin((hour + 3) * Math.PI / 12.0)) + (hr.nextDouble() - 0.5) * 3.0, 1, 48);
                double gust = wind * 1.42 + 2.0 + hr.nextDouble() * 4.0;
                double prob = precip ? clamp(dailyProbBase + 19 * phase + (hr.nextDouble() - 0.5) * 22, 0, 100)
                        : clamp(dailyProbBase + 10 * phase + (hr.nextDouble() - 0.5) * 14, 0, 100);
                double mm = 0;
                if (precip) {
                    double intensity = code == 51 || code == 56 ? 0.14 : code == 53 ? 0.3 : code == 55 ? 0.55
                            : code == 61 || code == 80 ? 0.55 : code == 63 || code == 81 ? 1.1 : code == 65 || code == 82 ? 2.3
                            : code == 66 || code == 67 ? 0.8 : code == 71 || code == 85 ? 0.3 : code == 73 ? 0.7 : code == 75 ? 1.4
                            : code == 77 ? 0.25 : code == 86 ? 0.9 : code >= 95 ? 1.6 : 0.5;
                    double active = 0.35 + 0.65 * Math.max(0, Math.sin((hour + 1) * 0.9 + (date.getDayOfYear() % 7)) + 0.35);
                    if (hr.nextDouble() < Math.max(0.25, prob / 100.0)) {
                        mm = intensity * active * (0.55 + hr.nextDouble() * 0.9);
                    }
                }
                double visibility = snow ? 3000 + hr.nextDouble() * 6000 : (precip ? 4500 + hr.nextDouble() * 7000 : 16000 + hr.nextDouble() * 11000);
                if (humidity > 92) visibility *= 0.55;
                double pressure = dailyPressure + (hr.nextDouble() - 0.5) * 5.0;
                double uv = 0;
                if (isDay && dayLenHours > 0) {
                    double rel = (hour + 0.5 - sunriseHour) / dayLenHours;
                    double shape = Math.max(0, Math.sin(Math.PI * clamp(rel, 0, 1)));
                    uv = uvMax * Math.pow(shape, 1.25);
                }
                double dew = temp - (100 - humidity) / 5.0;

                Model.Hour h = new Model.Hour();
                h.time = date + "T" + String.format(Locale.US, "%02d:00", hour);
                h.temperature = temp;
                h.apparentTemperature = apparent(temp, humidity, wind);
                h.humidity = humidity;
                h.dewPoint = dew;
                h.precipitationProbability = prob;
                h.precipitation = mm;
                h.rain = snow ? 0 : mm;
                h.showers = (code >= 80 && code <= 82 && !snow) ? mm : 0;
                h.snowfall = snow ? mm * 1.25 : 0;
                h.weatherCode = code;
                h.isDay = isDay;
                h.cloudCover = cloud;
                h.visibility = visibility;
                h.windSpeed = wind;
                h.windDirection = windDir;
                h.windGust = gust;
                h.uvIndex = uv;
                h.pressure = pressure;
                allHours.add(h);

                if (temp > tMax) tMax = temp;
                if (temp < tMin) tMin = temp;
                if (h.apparentTemperature > tMaxApp) tMaxApp = h.apparentTemperature;
                if (h.apparentTemperature < tMinApp) tMinApp = h.apparentTemperature;
                precipSum += mm;
                rainSum += h.rain;
                showersSum += h.showers;
                snowSum += h.snowfall;
                if (mm > 0.02) precipHours += 1;
                if (wind > windMax) windMax = wind;
                if (gust > gustMax) gustMax = gust;
                if (humidity > humidityMax) humidityMax = humidity;
                if (prob > probMax) probMax = prob;
            }
            d.temperatureMax = tMax;
            d.temperatureMin = tMin;
            d.apparentMax = tMaxApp;
            d.apparentMin = tMinApp;
            d.precipitationSum = precipSum;
            d.rainSum = rainSum;
            d.showersSum = showersSum;
            d.snowfallSum = snowSum;
            d.precipitationHours = precipHours;
            d.precipitationProbabilityMax = probMax;
            d.windSpeedMax = windMax;
            d.windGustMax = gustMax;
            d.windDirectionDominant = windDir;
            f.daily.add(d);
        }
        f.hourly = allHours;

        // ---------------- current ----------------
        Model.Hour nowHour = allHours.get(Math.max(0, Math.min(allHours.size() - 1, now.getHour())));
        Model.Day todayData = f.daily.get(0);
        Model.Current c = new Model.Current();
        c.time = now.format(ISO_MIN);
        c.temperature = nowHour.temperature + (now.getMinute() / 60.0 - 0.5) * 0.25;
        c.apparentTemperature = apparent(c.temperature, nowHour.humidity, nowHour.windSpeed);
        c.humidity = nowHour.humidity;
        c.precipitation = nowHour.precipitation;
        c.rain = nowHour.rain;
        c.showers = nowHour.showers;
        c.snowfall = nowHour.snowfall;
        c.weatherCode = nowHour.weatherCode;
        c.isDay = nowHour.isDay;
        c.cloudCover = nowHour.cloudCover;
        c.pressure = nowHour.pressure;
        c.windSpeed = nowHour.windSpeed;
        c.windDirection = nowHour.windDirection;
        c.windGust = nowHour.windGust;
        c.uvIndex = nowHour.uvIndex;
        c.dewPoint = nowHour.dewPoint;
        c.visibility = nowHour.visibility;
        c.precipProbability = nowHour.precipitationProbability;
        f.current = c;

        // ---------------- 15-minute precipitation ----------------
        LocalDateTime start = now.withMinute((now.getMinute() / 15) * 15).withSecond(0).withNano(0);
        boolean minutePrecip = WeatherCodes.hasPrecipitation(nowHour.weatherCode);
        boolean minuteSnow = WeatherCodes.isSnow(nowHour.weatherCode);
        double minuteIntensity = nowHour.weatherCode == 51 || nowHour.weatherCode == 53 || nowHour.weatherCode == 56 ? 0.18
                : nowHour.weatherCode == 61 || nowHour.weatherCode == 80 ? 0.45
                : nowHour.weatherCode == 63 || nowHour.weatherCode == 81 ? 0.85
                : nowHour.weatherCode == 65 || nowHour.weatherCode == 82 ? 1.6
                : minuteSnow ? 0.5 : nowHour.weatherCode >= 95 ? 1.2 : 0.3;
        Random mr = new Random(seedBase + now.toLocalDate().toEpochDay() * 409L + now.getHour());
        for (int i = 0; i < 12; i++) {
            Model.Minute m = new Model.Minute();
            m.time = start.plusMinutes(15L * i).format(ISO_MIN);
            m.weatherCode = nowHour.weatherCode;
            if (minutePrecip) {
                double wave = 0.45 + 0.55 * Math.max(0, Math.sin(i * 0.75 + 1.1));
                m.precipitation = minuteIntensity * wave * (0.6 + mr.nextDouble() * 0.7);
            } else {
                m.precipitation = 0;
            }
            f.minutely.add(m);
        }

        // ---------------- demo air quality ----------------
        Random ar = new Random(seedBase + today.toEpochDay() * 104729L + 17);
        double seasonSmog = (Math.abs(city.lat) > 30 && (now.getMonthValue() <= 2 || now.getMonthValue() >= 11)) ? 18 : 0;
        double aqiValue = clamp(34 + ar.nextDouble() * 54 + seasonSmog, 15, 185);
        Model.Air a = new Model.Air();
        a.time = now.format(ISO_MIN);
        a.usAqi = aqiValue;
        a.europeanAqi = aqiValue * 0.62;
        a.pm25 = aqiValue * (0.42 + ar.nextDouble() * 0.22);
        a.pm10 = a.pm25 * 1.28 + ar.nextDouble() * 12;
        a.ozone = 45 + ar.nextDouble() * 65;
        a.no2 = 8 + ar.nextDouble() * 28;
        a.so2 = 2 + ar.nextDouble() * 11;
        a.co = 220 + ar.nextDouble() * 420;
        f.air = a;

        return f;
    }

    private static ZoneId resolveZone(Model.City city) {
        try {
            if (city.timezone != null && !city.timezone.isEmpty()) return ZoneId.of(city.timezone);
        } catch (Exception ignored) {}
        return ZoneId.systemDefault();
    }

    private static long seed(Model.City city) {
        long s = 1125899906842597L;
        if (city.id != null) for (int i = 0; i < city.id.length(); i++) s = 31 * s + city.id.charAt(i);
        s = 31 * s + Math.round(city.lat * 1000.0);
        s = 31 * s + Math.round(city.lon * 1000.0);
        return s;
    }

    private static String clock(double minutesFromMidnight) {
        double m = minutesFromMidnight;
        if (m < 0) m = 0;
        if (m > 1439) m = 1439;
        int mins = (int) Math.round(m);
        return String.format(Locale.US, "%02d:%02d", mins / 60, mins % 60);
    }

    private static double apparent(double temp, double humidity, double windKmh) {
        // Heat index approximation for warm humid air; wind chill for cold air; otherwise air temperature.
        if (temp >= 27 && humidity >= 40) {
            double t = temp * 9 / 5 + 32;
            double r = humidity;
            double hi = -42.379 + 2.04901523 * t + 10.14333127 * r - 0.22475541 * t * r - 6.83783e-3 * t * t
                    - 5.481717e-2 * r * r + 1.22874e-3 * t * t * r + 8.5282e-4 * t * r * r - 1.99e-6 * t * t * r * r;
            return (hi - 32) * 5 / 9;
        }
        if (temp <= 10 && windKmh > 4.8) {
            double v = Math.pow(windKmh, 0.16);
            return 13.12 + 0.6215 * temp - 11.37 * v + 0.3965 * temp * v;
        }
        return temp;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
