package com.deliciousdiamond.tianqing;

/** WMO weather-code interpretation used by the service and the custom icon renderer. */
public final class WeatherCodes {
    private WeatherCodes() {}

    public static String label(int code) {
        switch (code) {
            case 0: return "晴";
            case 1: return "晴间多云";
            case 2: return "多云";
            case 3: return "阴";
            case 45: return "雾";
            case 48: return "雾凇";
            case 51: return "小毛毛雨";
            case 53: return "毛毛雨";
            case 55: return "大毛毛雨";
            case 56: return "冻毛毛雨";
            case 57: return "强冻毛毛雨";
            case 61: return "小雨";
            case 63: return "中雨";
            case 65: return "大雨";
            case 66: return "冻雨";
            case 67: return "强冻雨";
            case 71: return "小雪";
            case 73: return "中雪";
            case 75: return "大雪";
            case 77: return "米雪";
            case 80: return "小阵雨";
            case 81: return "阵雨";
            case 82: return "强阵雨";
            case 85: return "小阵雪";
            case 86: return "阵雪";
            case 95: return "雷阵雨";
            case 96: return "雷阵雨伴冰雹";
            case 99: return "强雷暴伴冰雹";
            default: return "多云";
        }
    }


    /** Shorter labels for compact daily rows. */
    public static String shortLabel(int code) {
        switch (code) {
            case 51: case 53: case 55: return "毛毛雨";
            case 56: case 57: return "冻毛毛雨";
            case 66: case 67: return "冻雨";
            case 80: return "小阵雨";
            case 82: return "强阵雨";
            case 85: return "小阵雪";
            case 86: return "阵雪";
            case 96: case 99: return "雷暴冰雹";
            default: return label(code);
        }
    }

    public static boolean isRain(int code) {
        return (code >= 51 && code <= 67) || (code >= 80 && code <= 82);
    }

    public static boolean isSnow(int code) {
        return (code >= 71 && code <= 77) || code == 85 || code == 86;
    }

    public static boolean isThunder(int code) {
        return code >= 95;
    }

    public static boolean hasPrecipitation(int code) {
        return isRain(code) || isSnow(code) || isThunder(code);
    }

    /** Weather that deserves a stronger icon colour. */
    public static boolean isHeavy(int code) {
        return code == 65 || code == 67 || code == 75 || code == 82 || code == 86 || code >= 95;
    }
}
