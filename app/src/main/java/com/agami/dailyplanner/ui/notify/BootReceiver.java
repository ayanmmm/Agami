package com.agami.dailyplanner.ui.notify;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Re-schedules today's reminders after a device reboot. Fires on
 * {@code BOOT_COMPLETED}; all previously-scheduled inexact alarms are lost
 * when the device powers off, so the full set is recomputed here.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            ReminderSync.scheduleAll(context);
        }
    }
}
