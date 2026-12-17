package com.podsetnik;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Posle restarta telefona (ili promene vremena) ponovo zakazuje alarme. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        AlarmScheduler.rescheduleAll(context);
        WidgetUpdater.refresh(context);
    }
}
