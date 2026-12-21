package com.deliciousdiamond.tianqing;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restores the daily reminder after reboot, app update or clock/time-zone changes. */
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            if (CityStore.isNotifyEnabled(context)) WeatherAlarmScheduler.schedule(context);
            else WeatherAlarmScheduler.cancel(context);
        }
    }
}
