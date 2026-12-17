package com.podsetnik;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Zakazivanje alarma: jednokratni, dnevni, godišnji. */
public final class AlarmScheduler {
    public static final String ACTION_FIRE = "com.podsetnik.action.ALARM";
    public static final String ACTION_DONE = "com.podsetnik.action.DONE";
    public static final String EXTRA_ID = "task_id";

    private AlarmScheduler() {
    }

    private static AlarmManager am(Context c) {
        return (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    }

    private static PendingIntent firePi(Context c, long id) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACTION_FIRE).putExtra(EXTRA_ID, id);
        return PendingIntent.getBroadcast(c, (int) id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        return am(c).canScheduleExactAlarms();
    }

    public static void schedule(Context c, Task t) {
        cancel(c, t.id);
        if (!t.hasAlarm()) return;
        long when = nextTrigger(t, System.currentTimeMillis());
        if (when <= 0) return;
        AlarmManager am = am(c);
        PendingIntent pi = firePi(c, t.id);
        try {
            if (canExact(c)) {
                Intent open = new Intent(c, EditorActivity.class);
                PendingIntent show = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE);
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        }
    }

    public static void cancel(Context c, long id) {
        am(c).cancel(firePi(c, id));
    }

    public static void rescheduleAll(Context c) {
        for (Task t : TaskStore.get(c).all()) {
            if (t.hasAlarm()) schedule(c, t);
        }
    }

    public static long nextTrigger(Task t, long now) {
        Calendar base = Calendar.getInstance();
        base.setTimeInMillis(t.alarmTime);
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        switch (t.alarmRepeat) {
            case Task.REPEAT_ONCE:
                return t.alarmTime > now ? t.alarmTime : 0;
            case Task.REPEAT_DAILY:
                c.set(Calendar.HOUR_OF_DAY, base.get(Calendar.HOUR_OF_DAY));
                c.set(Calendar.MINUTE, base.get(Calendar.MINUTE));
                if (c.getTimeInMillis() <= now) c.add(Calendar.DAY_OF_YEAR, 1);
                return c.getTimeInMillis();
            case Task.REPEAT_YEARLY:
                c.set(c.get(Calendar.YEAR), base.get(Calendar.MONTH), base.get(Calendar.DAY_OF_MONTH),
                        base.get(Calendar.HOUR_OF_DAY), base.get(Calendar.MINUTE), 0);
                if (c.getTimeInMillis() <= now) c.add(Calendar.YEAR, 1);
                return c.getTimeInMillis();
            default:
                return 0;
        }
    }

    public static String describe(Context c, Task t) {
        Date d = new Date(t.alarmTime);
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(d);
        switch (t.alarmRepeat) {
            case Task.REPEAT_ONCE:
                return c.getString(R.string.alarm_desc_once,
                        new SimpleDateFormat("dd.MM.yyyy.", Locale.getDefault()).format(d), time);
            case Task.REPEAT_DAILY:
                return c.getString(R.string.alarm_desc_daily, time);
            case Task.REPEAT_YEARLY:
                return c.getString(R.string.alarm_desc_yearly,
                        new SimpleDateFormat("dd.MM.", Locale.getDefault()).format(d), time);
            default:
                return "";
        }
    }
}
