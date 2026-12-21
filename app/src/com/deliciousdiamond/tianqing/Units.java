package com.deliciousdiamond.tianqing;

import android.graphics.Color;

import java.util.Locale;

/** Display-unit conversion and derived comfort / air-quality labels. */
public final class Units {
    public static final int TEMP_C = 0;
    public static final int TEMP_F = 1;
    public static final int WIND_KMH = 0;
    public static final int WIND_MS = 1;
    public static final int WIND_MPH = 2;
    public static final int WIND_BEAUFORT = 3;

    private Units() {}

    private static final double[] BEAUFORT_KMH = {1, 6, 12, 20, 29, 39, 50, 62, 75, 89, 103, 118, 200};

    public static double tempValue(double celsius, int unit) {
        if (Double.isNaN(celsius)) return Double.NaN;
        return unit == TEMP_F ? celsius * 9.0 / 5.0 + 32.0 : celsius;
    }

    public static int tempRound(double celsius, int unit) {
        if (Double.isNaN(celsius)) return 0;
        return (int) Math.round(tempValue(celsius, unit));
    }

    public static String degree(double celsius, int unit) {
        if (Double.isNaN(celsius)) return "--°";
        return tempRound(celsius, unit) + "°";
    }

    public static String tempText(double celsius, int unit) {
        if (Double.isNaN(celsius)) return "--";
        return tempRound(celsius, unit) + "°";
    }

    public static String tempWithUnit(double celsius, int unit) {
        if (Double.isNaN(celsius)) return "--";
        return tempRound(celsius, unit) + (unit == TEMP_F ? "°F" : "°C");
    }

    public static String tempUnitShort(int unit) { return unit == TEMP_F ? "°F" : "°C"; }
    public static String tempUnitLabel(int unit) { return unit == TEMP_F ? "华氏度 (°F)" : "摄氏度 (°C)"; }
    public static String tempUnitSeg(int unit) { return unit == TEMP_F ? "°F" : "°C"; }

    public static String windUnitLabel(int unit) {
        switch (unit) {
            case WIND_MS: return "米/秒";
            case WIND_MPH: return "英里/时";
            case WIND_BEAUFORT: return "风力等级";
            default: return "公里/时";
        }
    }

    public static String windUnitSeg(int unit) {
        switch (unit) {
            case WIND_MS: return "m/s";
            case WIND_MPH: return "mph";
            case WIND_BEAUFORT: return "级";
            default: return "km/h";
        }
    }

    public static int beaufort(double kmh) {
        if (Double.isNaN(kmh)) return 0;
        for (int i = 0; i < BEAUFORT_KMH.length; i++) {
            if (kmh < BEAUFORT_KMH[i]) return i;
        }
        return 12;
    }

    public static String windText(double kmh, int unit) {
        if (Double.isNaN(kmh)) return "--";
        switch (unit) {
            case WIND_MS: return String.format(Locale.US, "%.1f m/s", kmh / 3.6);
            case WIND_MPH: return String.format(Locale.US, "%.0f mph", kmh / 1.609344);
            case WIND_BEAUFORT: return beaufort(kmh) + " 级";
            default: return String.format(Locale.US, "%.0f km/h", kmh);
        }
    }

    public static String windDirection(double deg) {
        if (Double.isNaN(deg)) return "--";
        double d = ((deg % 360) + 360) % 360;
        String[] names = {"北风", "东北风", "东风", "东南风", "南风", "西南风", "西风", "西北风"};
        int idx = (int) Math.floor((d + 22.5) / 45.0) % 8;
        return names[idx];
    }

    public static String windDirEnglish(double deg) {
        if (Double.isNaN(deg)) return "--";
        double d = ((deg % 360) + 360) % 360;
        String[] names = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int idx = (int) Math.floor((d + 22.5) / 45.0) % 8;
        return names[idx];
    }

    public static String percent(double value) {
        if (Double.isNaN(value)) return "--";
        return Math.round(value) + "%";
    }

    public static String visibility(double meters) {
        if (Double.isNaN(meters)) return "--";
        if (meters >= 1000) return String.format(Locale.US, "%.1f km", meters / 1000.0);
        return Math.round(meters) + " m";
    }

    public static String pressure(double hPa) {
        if (Double.isNaN(hPa)) return "--";
        return Math.round(hPa) + " hPa";
    }

    public static String precip(double mm) {
        if (Double.isNaN(mm)) return "--";
        if (mm > 0 && mm < 0.1) return "< 0.1 mm";
        return String.format(Locale.US, "%.1f mm", mm);
    }

    public static String uvValue(double uv) {
        if (Double.isNaN(uv)) return "--";
        return String.format(Locale.US, "%.1f", uv);
    }

    public static String uvLevel(double uv) {
        if (Double.isNaN(uv)) return "暂无";
        if (uv < 3) return "低";
        if (uv < 6) return "中等";
        if (uv < 8) return "高";
        if (uv < 11) return "很高";
        return "极高";
    }

    public static String uvAdvice(double uv) {
        if (Double.isNaN(uv)) return "暂无紫外线数据";
        if (uv < 3) return "无需特别防护，外出可正常活动";
        if (uv < 6) return "外出建议涂抹防晒，佩戴遮阳帽";
        if (uv < 8) return "减少正午户外停留，做好防晒";
        if (uv < 11) return "避免正午暴晒，务必做好防晒";
        return "尽量避免户外活动，注意遮阳";
    }

    public static String humidityAdvice(double humidity) {
        if (Double.isNaN(humidity)) return "暂无湿度数据";
        if (humidity < 30) return "空气偏干，记得多补充水分";
        if (humidity < 65) return "体感较为舒适";
        if (humidity < 80) return "空气偏湿，体感略显黏腻";
        return "湿度很高，注意防潮与通风";
    }

    public static String visibilityLevel(double meters) {
        if (Double.isNaN(meters)) return "暂无";
        if (meters < 500) return "极差";
        if (meters < 2000) return "较差";
        if (meters < 5000) return "一般";
        if (meters < 10000) return "良好";
        return "通透";
    }

    public static String pressureTrend(double hPa) {
        if (Double.isNaN(hPa)) return "暂无";
        if (hPa < 1000) return "偏低";
        if (hPa > 1025) return "偏高";
        return "正常";
    }

    /** US AQI category, matching the EPA colour language. */
    public static String aqiLevel(double aqi) {
        if (Double.isNaN(aqi)) return "暂无数据";
        if (aqi <= 50) return "优";
        if (aqi <= 100) return "良";
        if (aqi <= 150) return "轻度污染";
        if (aqi <= 200) return "中度污染";
        if (aqi <= 300) return "重度污染";
        return "严重污染";
    }

    public static int aqiColor(double aqi) {
        if (Double.isNaN(aqi) || aqi <= 50) return Color.parseColor("#7EE2A8");
        if (aqi <= 100) return Color.parseColor("#F5D66B");
        if (aqi <= 150) return Color.parseColor("#F5A15D");
        if (aqi <= 200) return Color.parseColor("#F07C76");
        if (aqi <= 300) return Color.parseColor("#C09AF0");
        return Color.parseColor("#E98AA9");
    }

    public static String aqiAdvice(double aqi) {
        if (Double.isNaN(aqi)) return "当前城市暂无空气质量数据";
        if (aqi <= 50) return "空气质量令人满意，适合户外活动与开窗通风。";
        if (aqi <= 100) return "空气质量可接受，极少数敏感人群可减少长时间剧烈运动。";
        if (aqi <= 150) return "敏感人群应减少长时间户外活动，外出可佩戴口罩。";
        if (aqi <= 200) return "建议减少户外运动，敏感人群尽量留在室内并关闭门窗。";
        if (aqi <= 300) return "建议留在室内，外出请佩戴防护口罩，开启空气净化设备。";
        return "尽量避免外出，敏感人群如有不适请及时就医。";
    }

    public static int aqiBarFraction(double aqi) {
        if (Double.isNaN(aqi)) return 0;
        return (int) Math.max(0, Math.min(100, Math.round(aqi / 300.0 * 100)));
    }

    public static String gustText(double gust, double sustained, int windUnit) {
        if (Double.isNaN(gust)) return Units.windText(sustained, windUnit);
        return Units.windText(sustained, windUnit);
    }

    public static String round1(double v) {
        if (Double.isNaN(v)) return "--";
        return String.format(Locale.US, "%.1f", v);
    }
}
