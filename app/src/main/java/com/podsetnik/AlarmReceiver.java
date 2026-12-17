package com.podsetnik;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;

/** Okida se kad dođe vreme alarma; prikazuje obaveštenje sa zvukom alarma. */
public class AlarmReceiver extends BroadcastReceiver {
    static final String CHANNEL = "podsetnik_alarmi";

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent.getAction();
        long id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1);
        TaskStore store = TaskStore.get(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);

        if (AlarmScheduler.ACTION_DONE.equals(action)) {
            Task t = store.find(id);
            if (t != null) {
                t.done = true;
                store.update(t);
            }
            nm.cancel((int) id);
            return;
        }
        if (!AlarmScheduler.ACTION_FIRE.equals(action)) return;

        Task t = store.find(id);
        if (t == null) return;
        if (!t.done) showNotification(c, nm, t);

        if (t.alarmRepeat == Task.REPEAT_ONCE) {
            t.alarmRepeat = Task.REPEAT_NONE;
            t.alarmTime = 0;
            store.update(t);
        } else {
            AlarmScheduler.schedule(c, t);
        }
    }

    static void ensureChannel(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CHANNEL) != null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL,
                c.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 600, 300, 600, 300, 600});
        nm.createNotificationChannel(ch);
    }

    private void showNotification(Context c, NotificationManager nm, Task t) {
        if (Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        ensureChannel(c);

        Intent open = new Intent(c, EditorActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(c, (int) t.id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent done = new Intent(c, AlarmReceiver.class)
                .setAction(AlarmScheduler.ACTION_DONE)
                .putExtra(AlarmScheduler.EXTRA_ID, t.id);
        PendingIntent donePi = PendingIntent.getBroadcast(c, 100000 + (int) t.id, done,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(c.getString(t.important ? R.string.notif_title_important : R.string.notif_title))
                .setContentText(t.text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(t.text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .addAction(R.drawable.ic_check, c.getString(R.string.done_action), donePi)
                .build();
        nm.notify((int) t.id, n);
    }
}
