package com.deliciousdiamond.tianqing;

import android.app.Application;

public final class WeatherApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        try {
            if (CityStore.isNotifyEnabled(this)) WeatherAlarmScheduler.schedule(this);
        } catch (Exception ignored) {}
    }
}
