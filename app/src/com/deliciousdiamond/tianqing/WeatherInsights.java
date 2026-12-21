package com.deliciousdiamond.tianqing;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** On-device derivations: hero narrative, precipitation summary, alerts and lifestyle indices. */
public final class WeatherInsights {
    private WeatherInsights() {}

    public static final class Alert {
        public String title;
        public String detail;
        public int color;
        public int priority;
        public Alert(String title, String detail, int color, int priority) {
            this.title = title; this.detail = detail; this.color = color; this.priority = priority;
        }
    }

    public static final class LifeIndex {
        public String glyph;
        public String title;
        public String level;
        public String advice;
        public int container;
        public int onContainer;
        public LifeIndex(String glyph, String title, String level, String advice, int container, int onContainer) {
            this.glyph = glyph; this.title = title; this.level = level; this.advice = advice;
            this.container = container; this.onContainer = onContainer;
        }
    }

    public static String heroSummary(Model.Forecast f, int tempUnit) {
        if (f == null || f.daily.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        Model.Day today = f.daily.get(0);
        sb.append("今天").append(WeatherCodes.label(today.weatherCode));
        if (!Double.isNaN(today.temperatureMin) && !Double.isNaN(today.temperatureMax)) {
            sb.append("，气温 ").append(Units.tempText(today.temperatureMin, tempUnit))
                    .append("～").append(Units.tempText(today.temperatureMax, tempUnit));
        }
        if (f.daily.size() > 1) {
            Model.Day tomorrow = f.daily.get(1);
            if (tomorrow.weatherCode != today.weatherCode && !WeatherCodes.hasPrecipitation(today.weatherCode) && WeatherCodes.hasPrecipitation(tomorrow.weatherCode)) {
                sb.append("；明天转").append(WeatherCodes.shortLabel(tomorrow.weatherCode));
            } else if (WeatherCodes.isHeavy(tomorrow.weatherCode)) {
                sb.append("；明天注意").append(WeatherCodes.shortLabel(tomorrow.weatherCode));
            }
        }
        sb.append("。");
        String advice = "";
        double prob = today.precipitationProbabilityMax;
        if (!Double.isNaN(prob) && prob >= 50) advice = "外出记得带伞。";
        else if (!Double.isNaN(today.uvIndexMax) && today.uvIndexMax >= 8) advice = "紫外线较强，注意防晒。";
        else if (!Double.isNaN(today.temperatureMax) && today.temperatureMax >= 35) advice = "天气炎热，注意补水防暑。";
        else if (!Double.isNaN(today.temperatureMin) && today.temperatureMin <= -5) advice = "天气寒冷，注意防寒保暖。";
        else if (!Double.isNaN(today.windSpeedMax) && today.windSpeedMax >= 39) advice = "风力较大，外出注意安全。";
        else if (!Double.isNaN(today.temperatureMax) && !Double.isNaN(today.temperatureMin) && today.temperatureMax - today.temperatureMin >= 12) advice = "昼夜温差较大，注意增减衣物。";
        sb.append(advice);
        return sb.toString();
    }

    public static String precipSummary(Model.Forecast f) {
        if (f == null || f.minutely.isEmpty()) return "暂无分钟级降水数据";
        int n = f.minutely.size();
        int first = -1, last = -1;
        double peak = 0;
        boolean snow = WeatherCodes.isSnow(f.current.weatherCode);
        for (int i = 0; i < n; i++) {
            Model.Minute m = f.minutely.get(i);
            if (WeatherCodes.isSnow(m.weatherCode)) snow = true;
            if (m.precipitation > 0.02) {
                if (first < 0) first = i;
                last = i;
                peak = Math.max(peak, m.precipitation);
            }
        }
        String what = snow ? "降雪" : "降水";
        if (first < 0) return "未来 3 小时无明显" + what + "，出行安排更从容。";
        if (first == 0) {
            if (last >= n - 1) return what + "正在持续，预计未来 3 小时仍会继续，出门记得带伞。";
            return what + "正在发生，预计约 " + ((last + 1) * 15) + " 分钟后逐渐减弱。";
        }
        String starts = "预计约 " + (first * 15) + " 分钟后开始" + what;
        if (last >= n - 1) return starts + "，并可能持续至 3 小时后，请提前准备。";
        return starts + "，请提前准备雨具。";
    }

    public static List<Alert> alerts(Model.Forecast f, int tempUnit, int windUnit) {
        List<Alert> list = new ArrayList<>();
        if (f == null || f.daily.isEmpty()) return list;
        Set<String> seen = new HashSet<>();
        int daysToCheck = Math.min(2, f.daily.size());
        for (int i = 0; i < daysToCheck; i++) {
            Model.Day d = f.daily.get(i);
            String prefix = i == 0 ? "今天" : "明天";
            if (!Double.isNaN(d.temperatureMax) && d.temperatureMax >= 35 && seen.add("heat")) {
                list.add(new Alert("高温提醒", prefix + "最高气温 " + Units.tempText(d.temperatureMax, tempUnit) + "，注意防暑补水，避免正午长时间户外活动。", 0xFFF5A15D, 1));
            }
            if (!Double.isNaN(d.temperatureMin) && d.temperatureMin <= -8 && seen.add("cold")) {
                list.add(new Alert("低温提醒", prefix + "最低气温 " + Units.tempText(d.temperatureMin, tempUnit) + "，注意防寒保暖，谨防冻伤。", 0xFF8FD8FF, 1));
            }
            if (i == 1 && seen.add("drop")) {
                Model.Day prev = f.daily.get(0);
                double drop = Double.NaN;
                if (!Double.isNaN(prev.temperatureMax) && !Double.isNaN(d.temperatureMax)) drop = prev.temperatureMax - d.temperatureMax;
                if (Double.isNaN(drop) && !Double.isNaN(prev.temperatureMin) && !Double.isNaN(d.temperatureMin)) drop = prev.temperatureMin - d.temperatureMin;
                if (!Double.isNaN(drop) && drop >= 8) {
                    list.add(new Alert("降温提醒", "明天较今天明显降温，降幅约 " + Math.round(tempUnit == Units.TEMP_F ? drop * 9 / 5 : drop) + "°，请及时添衣。", 0xFFF5D66B, 1));
                } else {
                    seen.remove("drop");
                }
            }
            if (!Double.isNaN(d.precipitationSum) && d.precipitationSum >= 50 && seen.add("heavyrain")) {
                list.add(new Alert("强降雨提醒", prefix + "累计降水量预计 " + Units.precip(d.precipitationSum) + "，注意防范积水，减少涉水出行。", 0xFFF07C76, 0));
            } else if (!Double.isNaN(d.precipitationSum) && d.precipitationSum >= 25 && seen.add("heavyrain")) {
                list.add(new Alert("降雨提醒", prefix + "降水较明显，累计约 " + Units.precip(d.precipitationSum) + "，出行请带好雨具。", 0xFFF5A15D, 2));
            }
            if (WeatherCodes.isThunder(d.weatherCode) && seen.add("thunder")) {
                list.add(new Alert("雷电提醒", prefix + "可能出现雷阵雨，户外活动请远离高处、水面与孤立大树。", 0xFFF07C76, 0));
            }
            if (WeatherCodes.isSnow(d.weatherCode) && !Double.isNaN(d.temperatureMin) && d.temperatureMin <= 1 && seen.add("ice")) {
                list.add(new Alert("道路结冰提醒", prefix + "有降雪且气温偏低，路面可能湿滑结冰，出行请减速慢行。", 0xFF8FD8FF, 1));
            }
            if ((d.weatherCode == 45 || d.weatherCode == 48) && seen.add("fog")) {
                list.add(new Alert("大雾提醒", prefix + "有雾，能见度较低，驾车请开启雾灯并保持车距。", 0xFFF5D66B, 2));
            }
            if (!Double.isNaN(d.windGustMax) && d.windGustMax >= 62 && seen.add("wind")) {
                list.add(new Alert("大风提醒", prefix + "阵风可达 " + Units.windText(d.windGustMax, windUnit) + "，请收好阳台物品，远离临时搭建物。", 0xFFF5A15D, 1));
            } else if (!Double.isNaN(d.windSpeedMax) && d.windSpeedMax >= 39 && seen.add("wind")) {
                list.add(new Alert("大风提醒", prefix + "平均风力较强，最大风速约 " + Units.windText(d.windSpeedMax, windUnit) + "，外出注意安全。", 0xFFF5D66B, 2));
            }
        }
        if (f.air != null && !Double.isNaN(f.air.usAqi) && f.air.usAqi > 150) {
            list.add(new Alert("空气质量提醒", "空气质量为" + Units.aqiLevel(f.air.usAqi) + "，AQI " + Math.round(f.air.usAqi) + "。" + Units.aqiAdvice(f.air.usAqi), Units.aqiColor(f.air.usAqi), f.air.usAqi > 200 ? 0 : 1));
        }
        Collections.sort(list, new Comparator<Alert>() {
            @Override public int compare(Alert a, Alert b) { return Integer.compare(a.priority, b.priority); }
        });
        if (list.size() > 4) return new ArrayList<>(list.subList(0, 4));
        return list;
    }

    public static List<LifeIndex> lifeIndices(Model.Forecast f, int tempUnit, int windUnit) {
        List<LifeIndex> out = new ArrayList<>();
        if (f == null || f.daily.isEmpty()) return out;
        Model.Day d = f.daily.get(0);
        Model.Day tomorrow = f.daily.size() > 1 ? f.daily.get(1) : null;
        boolean precip = WeatherCodes.hasPrecipitation(d.weatherCode);
        boolean tomorrowPrecip = tomorrow != null && WeatherCodes.hasPrecipitation(tomorrow.weatherCode);
        double prob = d.precipitationProbabilityMax;
        double uv = d.uvIndexMax;
        double high = d.temperatureMax, low = d.temperatureMin;
        double windMax = d.windSpeedMax, gustMax = d.windGustMax;
        double aqi = f.air == null ? Double.NaN : f.air.usAqi;
        double cloud = f.current.cloudCover;

        // 1. clothing
        String level, advice;
        if (Double.isNaN(high)) { level = "适中"; advice = "根据体感及时增减衣物"; }
        else if (high >= 30) { level = "炎热"; advice = "短袖短裤，注意防暑防晒"; }
        else if (high >= 25) { level = "偏热"; advice = "短袖薄衫，早晚可备薄外套"; }
        else if (high >= 18) { level = "舒适"; advice = "长袖衬衫或薄外套即可"; }
        else if (high >= 10) { level = "微凉"; advice = "夹克、风衣等外套更合适"; }
        else if (high >= 0) { level = "寒冷"; advice = "毛衣加厚外套，注意保暖"; }
        else { level = "严寒"; advice = "羽绒服、帽子手套齐备"; }
        out.add(new LifeIndex("衣", "穿衣", level, advice, Ui.PRIMARY_CONTAINER, Ui.ON_PRIMARY_CONTAINER));

        // 2. morning exercise
        if (precip || (prob >= 60) || (gustMax >= 62) || (!Double.isNaN(aqi) && aqi > 150) || (!Double.isNaN(low) && low <= -5)) {
            level = "不宜"; advice = "有降水或空气、气温条件不佳，建议室内运动";
        } else if ((Double.isNaN(aqi) || aqi <= 100) && !Double.isNaN(low) && low >= 3 && !Double.isNaN(high) && high <= 32) {
            level = "适宜"; advice = "清晨空气不错，适合慢跑或散步";
        } else {
            level = "较适宜"; advice = "出门前留意气温与风力变化";
        }
        out.add(new LifeIndex("练", "晨练", level, advice, Ui.SECONDARY_CONTAINER, Ui.ON_SECONDARY_CONTAINER));

        // 3. UV
        level = Units.uvLevel(uv);
        advice = Units.uvAdvice(uv);
        out.add(new LifeIndex("紫", "紫外线", level, advice, Ui.TERTIARY_CONTAINER, Ui.ON_TERTIARY_CONTAINER));

        // 4. umbrella
        if (precip || (!Double.isNaN(prob) && prob >= 50)) { level = "建议带伞"; advice = "降水概率较高，折叠伞更轻便"; }
        else if (tomorrowPrecip || (!Double.isNaN(prob) && prob >= 20)) { level = "备一把伞"; advice = "存在短时降水可能，可备折叠伞"; }
        else { level = "无需带伞"; advice = "全天降水概率较低"; }
        out.add(new LifeIndex("伞", "雨伞", level, advice, Ui.PRIMARY_CONTAINER, Ui.ON_PRIMARY_CONTAINER));

        // 5. car wash
        if (precip || tomorrowPrecip) { level = "不宜洗车"; advice = "今明两天有降水，洗车后容易变脏"; }
        else if (!Double.isNaN(gustMax) && gustMax >= 50) { level = "注意风沙"; advice = "风力较大，洗车后易沾灰尘"; }
        else { level = "适宜洗车"; advice = "天气平稳，未来一天无明显降水"; }
        out.add(new LifeIndex("车", "洗车", level, advice, Ui.SECONDARY_CONTAINER, Ui.ON_SECONDARY_CONTAINER));

        // 6. drying
        if (precip) { level = "不宜晾晒"; advice = "有降水，建议在室内晾晒"; }
        else if (d.weatherCode == 0 || d.weatherCode == 1) { level = "适宜晾晒"; advice = "阳光与通风条件都不错"; }
        else if (d.weatherCode == 2) { level = "较适宜"; advice = "云量一般，可适时晾晒"; }
        else { level = "较适宜"; advice = "天空云量较多，注意天气变化"; }
        out.add(new LifeIndex("晒", "晾晒", level, advice, Ui.TERTIARY_CONTAINER, Ui.ON_TERTIARY_CONTAINER));

        // 7. cold risk
        double diff = high - low;
        if ((!Double.isNaN(diff) && diff >= 12) || (!Double.isNaN(low) && low <= 3) || (precip && !Double.isNaN(low) && low <= 12) || (!Double.isNaN(gustMax) && gustMax >= 50)) {
            level = "易发"; advice = "温差大或天气湿冷，注意及时添衣";
        } else {
            level = "少发"; advice = "天气较稳定，保持规律作息";
        }
        out.add(new LifeIndex("感", "感冒", level, advice, Ui.PRIMARY_CONTAINER, Ui.ON_PRIMARY_CONTAINER));

        // 8. outdoor sports
        if (precip || (!Double.isNaN(aqi) && aqi > 150) || (!Double.isNaN(high) && high >= 35) || (!Double.isNaN(low) && low <= -8) || (!Double.isNaN(gustMax) && gustMax >= 62)) {
            level = "不宜户外"; advice = "建议选择室内运动，留意身体感受";
        } else if ((Double.isNaN(aqi) || aqi <= 100) && !Double.isNaN(high) && high >= 8 && high <= 30) {
            level = "适宜"; advice = "天气和空气条件都不错，适合户外运动";
        } else {
            level = "较适宜"; advice = "运动前做好热身，出汗后及时补水";
        }
        out.add(new LifeIndex("动", "运动", level, advice, Ui.SECONDARY_CONTAINER, Ui.ON_SECONDARY_CONTAINER));

        return out;
    }

    public static String cloudCaption(double cloud) {
        if (Double.isNaN(cloud)) return "暂无云量数据";
        if (cloud < 20) return "天空晴朗，云量很少";
        if (cloud < 50) return "云量较少，阳光时隐时现";
        if (cloud < 80) return "多云，云层较为明显";
        return "天空阴沉，云层较厚";
    }

    public static String apparentCaption(double actualC, double apparentC, int unit) {
        if (Double.isNaN(actualC) || Double.isNaN(apparentC)) return "受湿度与风力影响";
        double a = Units.tempValue(apparentC, unit);
        double b = Units.tempValue(actualC, unit);
        double diff = a - b;
        if (Math.abs(diff) < 0.5) return "体感与实际温度相近";
        return "体感较实际" + (diff > 0 ? "高" : "低") + "约 " + Math.round(Math.abs(diff)) + "°";
    }

    public static String uvCaption(Model.Forecast f) {
        if (f == null || f.current == null) return "";
        double uv = f.current.uvIndex;
        if (Double.isNaN(uv)) return "暂无紫外线数据";
        if (!f.current.isDay || uv <= 0.01) return "当前无紫外线，夜间无需防晒";
        return Units.uvAdvice(uv);
    }

    public static String visibilityCaption(double meters) {
        if (Double.isNaN(meters)) return "暂无能见度数据";
        return "能见度等级 · " + Units.visibilityLevel(meters);
    }

    public static LocalDate cityToday(Model.Forecast f) {
        return TimeUtils.nowAt(f == null ? 0 : f.utcOffsetSeconds).toLocalDate();
    }
}
