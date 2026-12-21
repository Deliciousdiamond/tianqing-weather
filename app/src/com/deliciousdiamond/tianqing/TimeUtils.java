package com.deliciousdiamond.tianqing;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/** All date/time helpers work with the selected city's UTC offset. */
public final class TimeUtils {
    private TimeUtils() {}

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    public static LocalDateTime parseDateTime(String iso) {
        if (iso == null || iso.isEmpty()) return null;
        try {
            if (iso.length() == 10) return LocalDate.parse(iso).atStartOfDay();
            return LocalDateTime.parse(iso);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static LocalDate parseDate(String iso) {
        if (iso == null || iso.isEmpty()) return null;
        try { return LocalDate.parse(iso); } catch (DateTimeParseException e) { return null; }
    }

    public static ZoneOffset offset(int utcOffsetSeconds) {
        return ZoneOffset.ofTotalSeconds(utcOffsetSeconds);
    }

    public static LocalDateTime nowAt(int utcOffsetSeconds) {
        return LocalDateTime.now(offset(utcOffsetSeconds));
    }

    public static String dateLabel(LocalDate d) {
        if (d == null) return "";
        return d.getMonthValue() + "月" + d.getDayOfMonth() + "日";
    }

    public static String weekdayCN(DayOfWeek dow) {
        switch (dow) {
            case MONDAY: return "周一";
            case TUESDAY: return "周二";
            case WEDNESDAY: return "周三";
            case THURSDAY: return "周四";
            case FRIDAY: return "周五";
            case SATURDAY: return "周六";
            default: return "周日";
        }
    }

    public static String dayName(LocalDate date, LocalDate today) {
        if (date == null) return "";
        long diff = ChronoUnit.DAYS.between(today, date);
        if (diff == 0) return "今天";
        if (diff == 1) return "明天";
        if (diff == 2) return "后天";
        return weekdayCN(date.getDayOfWeek());
    }

    public static String formatTime(String iso) {
        LocalDateTime t = parseDateTime(iso);
        return t == null ? "--:--" : t.format(HM);
    }

    public static String formatDateTimeCN(LocalDateTime t) {
        if (t == null) return "";
        return (t.getMonthValue()) + "月" + t.getDayOfMonth() + "日 " + weekdayCN(t.getDayOfWeek());
    }

    public static String formatUpdated(long millis, int offsetSeconds) {
        LocalDateTime t = Instant.ofEpochMilli(millis).atOffset(offset(offsetSeconds)).toLocalDateTime();
        return t.format(HM);
    }

    public static String formatLocalNow(int offsetSeconds) {
        return nowAt(offsetSeconds).format(HM);
    }

    public static String durationCN(double seconds) {
        if (Double.isNaN(seconds) || seconds <= 0) return "--";
        long mins = Math.round(seconds / 60.0);
        long h = mins / 60;
        long m = mins % 60;
        if (h <= 0) return m + " 分钟";
        return h + " 小时 " + m + " 分";
    }

    public static String daylightCN(Model.Day day) {
        if (day == null) return "--";
        if (!Double.isNaN(day.daylightSeconds)) return durationCN(day.daylightSeconds);
        LocalDateTime rise = parseDateTime(day.sunrise);
        LocalDateTime set = parseDateTime(day.sunset);
        if (rise == null || set == null) return "--";
        return durationCN(Duration.between(rise, set).getSeconds());
    }

    public static final class Moon {
        public String name;
        public double illumination;
        public double ageDays;
    }

    public static Moon moonPhase(LocalDate localDate) {
        Moon m = new Moon();
        if (localDate == null) localDate = LocalDate.now();
        // Reference new moon: 2000-01-06 18:14 UTC, synodic month = 29.530588853 days.
        Instant ref = LocalDateTime.of(2000, 1, 6, 18, 14).toInstant(ZoneOffset.UTC);
        Instant at = localDate.atTime(12, 0).toInstant(ZoneOffset.UTC);
        double days = Duration.between(ref, at).getSeconds() / 86400.0;
        double cycles = days / 29.530588853;
        double phase = cycles - Math.floor(cycles);
        m.ageDays = phase * 29.530588853;
        m.illumination = (1 - Math.cos(2 * Math.PI * phase)) / 2.0;
        double p = phase;
        if (p < 0.03 || p >= 0.97) m.name = "新月";
        else if (p < 0.22) m.name = "娥眉月";
        else if (p < 0.28) m.name = "上弦月";
        else if (p < 0.47) m.name = "盈凸月";
        else if (p < 0.53) m.name = "满月";
        else if (p < 0.72) m.name = "亏凸月";
        else if (p < 0.78) m.name = "下弦月";
        else m.name = "残月";
        return m;
    }

    public static boolean isDayAt(Model.Day day, LocalDateTime now) {
        LocalDateTime rise = day == null ? null : parseDateTime(day.sunrise);
        LocalDateTime set = day == null ? null : parseDateTime(day.sunset);
        if (rise == null || set == null || now == null) return false;
        return !now.isBefore(rise) && now.isBefore(set);
    }

    /** 0 at sunrise, 1 at sunset; clamped outside daylight. */
    public static float daylightProgress(Model.Day day, LocalDateTime now) {
        if (day == null || now == null) return 0f;
        LocalDateTime rise = parseDateTime(day.sunrise);
        LocalDateTime set = parseDateTime(day.sunset);
        if (rise == null || set == null) return 0f;
        long total = Duration.between(rise, set).getSeconds();
        if (total <= 0) return 0f;
        long elapsed = Duration.between(rise, now).getSeconds();
        return Math.max(0f, Math.min(1f, elapsed / (float) total));
    }

    public static String hourLabel(LocalDateTime t) {
        return t == null ? "" : t.format(HM);
    }

    public static int findHourIndex(java.util.List<Model.Hour> hours, String currentTime) {
        if (hours == null || hours.isEmpty()) return 0;
        String target = currentTime == null ? "" : currentTime;
        if (target.length() >= 13) target = target.substring(0, 13) + ":00";
        for (int i = 0; i < hours.size(); i++) {
            if (hours.get(i).time.compareTo(target) >= 0) return i;
        }
        return 0;
    }
}
