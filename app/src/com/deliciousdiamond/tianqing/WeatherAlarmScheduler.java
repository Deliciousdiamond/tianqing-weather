package com.deliciousdiamond.tianqing;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/** Schedules the optional once-a-day local weather notification. */
public final class WeatherAlarmScheduler {
    public static final String CHANNEL_ID = "daily_weather";
    public static final String ACTION_DAILY = "com.deliciousdiamond.tianqing.ACTION_DAILY_WEATHER";
    private static final int REQUEST_ALARM = 7001;
    private static final int REQUEST_OPEN = 7100;

    private WeatherAlarmScheduler() {}

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm == null) return;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    context.getString(R.string.notify_channel_name), NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.notify_channel_desc));
            channel.setShowBadge(false);
            channel.enableVibration(false);
            nm.createNotificationChannel(channel);
            CityStore.setNotifyChannel(context);
        }
    }

    private static PendingIntent alarmIntent(Context context) {
        Intent intent = new Intent(context, WeatherNotifyReceiver.class).setAction(ACTION_DAILY);
        return PendingIntent.getBroadcast(context, REQUEST_ALARM, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static PendingIntent openAppIntent(Context context) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(context, REQUEST_OPEN, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context context) {
        if (!CityStore.isNotifyEnabled(context)) return;
        try {
            ensureChannel(context);
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            int hour = CityStore.getNotifyHour(context);
            int minute = CityStore.getNotifyMinute(context);
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, minute);
            if (!cal.after(Calendar.getInstance())) cal.add(Calendar.DAY_OF_YEAR, 1);
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), AlarmManager.INTERVAL_DAY, alarmIntent(context));
        } catch (Exception ignored) {}
    }

    public static void cancel(Context context) {
        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(alarmIntent(context));
        } catch (Exception ignored) {}
    }

    public static void reschedule(Context context) {
        cancel(context);
        if (CityStore.isNotifyEnabled(context)) schedule(context);
    }
}
