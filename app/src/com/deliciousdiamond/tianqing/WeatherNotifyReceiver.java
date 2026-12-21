package com.deliciousdiamond.tianqing;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.ArrayList;

/** Builds the optional daily notification with a fresh fetch when possible. */
public final class WeatherNotifyReceiver extends BroadcastReceiver {
    private static final int NOTIFY_ID = 1001;

    @Override public void onReceive(final Context context, Intent intent) {
        if (!CityStore.isNotifyEnabled(context)) return;
        final Context app = context.getApplicationContext();
        if (!canNotify(app)) return;
        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override public void run() {
                try { show(app); } catch (Exception ignored) {} finally { pending.finish(); }
            }
        }, "tianqing-notify").start();
    }

    private boolean canNotify(Context app) {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                if (app.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return false;
            } catch (Exception ignored) {}
        }
        NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm != null && nm.areNotificationsEnabled();
    }

    private void show(Context app) {
        Model.City city = CityStore.getSelected(app);
        if (city == null) return;
        boolean offline = CityStore.isOfflineMode(app);
        Model.Forecast f = null;
        if (offline) {
            f = DemoWeatherGenerator.generate(city);
        } else {
            CacheStore.Entry cached = CacheStore.read(app, city.id);
            try {
                String fj = WeatherApi.fetchForecast(city);
                String aj = null;
                try { aj = WeatherApi.fetchAir(city); } catch (Exception ignored) {}
                long now = System.currentTimeMillis();
                f = ForecastParser.parse(city, fj, aj, now, false);
                CacheStore.save(app, city.id, fj, aj, now);
            } catch (Exception e) {
                if (cached != null) {
                    try {
                        f = ForecastParser.parse(city, cached.forecastJson, cached.airJson, cached.savedAt, false);
                        f.fromCache = true;
                    } catch (Exception ignored) { f = null; }
                }
            }
        }

        WeatherAlarmScheduler.ensureChannel(app);
        Notification.Builder b = new Notification.Builder(app, WeatherAlarmScheduler.CHANNEL_ID);
        b.setSmallIcon(R.drawable.ic_stat_weather);
        b.setColor(0xFF0C4A6E);
        b.setContentIntent(WeatherAlarmScheduler.openAppIntent(app));
        b.setAutoCancel(true);
        b.setShowWhen(true);
        b.setCategory(Notification.CATEGORY_STATUS);

        if (f == null) {
            b.setContentTitle(city.name + " · 天青天气");
            b.setContentText("点按打开应用，获取最新天气与未来预报");
            b.setStyle(new Notification.BigTextStyle().bigText("点按打开天青天气，获取当前天气、未来 16 天预报、空气质量与生活指数。"));
        } else {
            int tempUnit = CityStore.getTempUnit(app);
            String title = city.name + " · " + (f.demo ? "离线演示" : (f.fromCache ? "天气缓存" : "今日天气"));
            b.setContentTitle(title);
            b.setContentText(buildLine(f, tempUnit));
            b.setStyle(new Notification.BigTextStyle().bigText(buildBig(f, tempUnit)));
            try { WeatherWidgetProvider.updateAll(app, f, tempUnit); } catch (Exception ignored) {}
        }
        try {
            NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTIFY_ID, b.build());
        } catch (Exception ignored) {}
    }

    private static String buildLine(Model.Forecast f, int tempUnit) {
        StringBuilder sb = new StringBuilder();
        sb.append(WeatherCodes.label(f.current.weatherCode)).append("，");
        if (!f.daily.isEmpty()) {
            Model.Day d = f.daily.get(0);
            sb.append(Units.tempText(d.temperatureMin, tempUnit)).append("~").append(Units.tempText(d.temperatureMax, tempUnit));
            sb.append("，降水概率 ").append(Units.percent(d.precipitationProbabilityMax));
        } else {
            sb.append("当前 ").append(Units.tempWithUnit(f.current.temperature, tempUnit));
        }
        if (f.air != null && !Double.isNaN(f.air.usAqi)) sb.append("，空气").append(Units.aqiLevel(f.air.usAqi));
        sb.append("。");
        return sb.toString();
    }

    private static String buildBig(Model.Forecast f, int tempUnit) {
        StringBuilder sb = new StringBuilder();
        sb.append(buildLine(f, tempUnit));
        sb.append("\n").append(WeatherInsights.heroSummary(f, tempUnit));
        sb.append("\n").append(WeatherInsights.precipSummary(f));
        if (f.demo) sb.append("\n离线演示数据，仅供预览，不代表真实天气预报。");
        else if (f.fromCache) sb.append("\n网络暂时不可用，以上为上次缓存的数据。");
        return sb.toString();
    }
}
