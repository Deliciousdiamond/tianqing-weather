package com.deliciousdiamond.tianqing;

/** WMO weather-code interpretation used by the service and the custom icon renderer. */
public final class WeatherCodes {
    public static final int SCENE_CLEAR_DAY = 0;
    public static final int SCENE_CLEAR_NIGHT = 1;
    public static final int SCENE_PARTLY_DAY = 2;
    public static final int SCENE_PARTLY_NIGHT = 3;
    public static final int SCENE_CLOUDY_DAY = 4;
    public static final int SCENE_CLOUDY_NIGHT = 5;
    public static final int SCENE_OVERCAST = 6;
    public static final int SCENE_FOG = 7;
    public static final int SCENE_RAIN = 8;
    public static final int SCENE_SNOW = 9;
    public static final int SCENE_THUNDER = 10;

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

    public static int sceneFor(int code, boolean isDay) {
        switch (code) {
            case 0: return isDay ? SCENE_CLEAR_DAY : SCENE_CLEAR_NIGHT;
            case 1:
            case 2: return isDay ? SCENE_PARTLY_DAY : SCENE_PARTLY_NIGHT;
            case 3: return isDay ? SCENE_CLOUDY_DAY : SCENE_CLOUDY_NIGHT;
            case 45:
            case 48: return SCENE_FOG;
            case 51: case 53: case 55: case 56: case 57:
            case 61: case 63: case 65: case 66: case 67:
            case 80: case 81: case 82: return SCENE_RAIN;
            case 71: case 73: case 75: case 77: case 85: case 86: return SCENE_SNOW;
            case 95: case 96: case 99: return SCENE_THUNDER;
            default: return isDay ? SCENE_PARTLY_DAY : SCENE_PARTLY_NIGHT;
        }
    }

    public static int sceneFor(Model.Forecast f) {
        if (f == null || f.current == null) return SCENE_CLEAR_NIGHT;
        return sceneFor(f.current.weatherCode, f.current.isDay);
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
