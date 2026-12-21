package com.deliciousdiamond.tianqing;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.widget.RemoteViews;

/** Home-screen widget showing the selected city, refreshed whenever the app or reminder has data. */
public final class WeatherWidgetProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        Model.City city = CityStore.getSelected(context);
        Model.Forecast f = city == null ? null : WeatherRepository.get(context).loadLocalOnly(city, CityStore.isOfflineMode(context));
        int unit = CityStore.getTempUnit(context);
        RemoteViews views = buildViews(context, f, unit);
        for (int id : appWidgetIds) appWidgetManager.updateAppWidget(id, views);
    }

    public static void updateAll(Context context, Model.Forecast forecast, int tempUnit) {
        if (context == null || forecast == null) return;
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, WeatherWidgetProvider.class));
            if (ids == null || ids.length == 0) return;
            RemoteViews views = buildViews(context, forecast, tempUnit);
            for (int id : ids) mgr.updateAppWidget(id, views);
        } catch (Exception ignored) {}
    }

    private static RemoteViews buildViews(Context context, Model.Forecast f, int unit) {
        RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_weather);
        rv.setOnClickPendingIntent(R.id.widget_root, WeatherAlarmScheduler.openAppIntent(context));
        Model.City city = (f != null && f.city != null) ? f.city : CityStore.getSelected(context);
        if (f == null || f.current == null) {
            rv.setTextViewText(R.id.widget_city, city == null ? "天青天气" : city.name);
            rv.setTextViewText(R.id.widget_status, "尚未获取天气");
            rv.setTextViewText(R.id.widget_temp, "--°");
            rv.setTextViewText(R.id.widget_condition, "点按打开应用");
            rv.setTextViewText(R.id.widget_range, "");
            rv.setTextViewText(R.id.widget_footer, "点按获取实时天气与未来 16 天预报");
            rv.setImageViewBitmap(R.id.widget_icon, makeIcon(context, 1, true));
            return rv;
        }
        rv.setTextViewText(R.id.widget_city, city == null ? f.city.name : city.name);
        String status;
        if (f.demo) status = "离线演示 · 非实时";
        else status = "更新于 " + TimeUtils.formatUpdated(f.fetchedAt, f.utcOffsetSeconds);
        rv.setTextViewText(R.id.widget_status, status);
        rv.setTextViewText(R.id.widget_temp, Units.tempText(f.current.temperature, unit));
        rv.setTextViewText(R.id.widget_condition, WeatherCodes.label(f.current.weatherCode));
        if (!f.daily.isEmpty()) {
            Model.Day d = f.daily.get(0);
            rv.setTextViewText(R.id.widget_range, "最高 " + Units.tempText(d.temperatureMax, unit) + " · 最低 " + Units.tempText(d.temperatureMin, unit));
            rv.setTextViewText(R.id.widget_footer, "降水概率 " + Units.percent(d.precipitationProbabilityMax) + " · 点按查看完整预报");
        } else {
            rv.setTextViewText(R.id.widget_range, "");
            rv.setTextViewText(R.id.widget_footer, "点按查看完整预报");
        }
        rv.setImageViewBitmap(R.id.widget_icon, makeIcon(context, f.current.weatherCode, f.current.isDay));
        return rv;
    }

    private static Bitmap makeIcon(Context context, int code, boolean isDay) {
        int size = Ui.dp(context, 36);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        WeatherGlyph.draw(canvas, code, isDay, size / 2f, size / 2f, size * 0.94f);
        return bmp;
    }
}
