package com.podsetnik;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.RemoteViews;

/**
 * Widget preko celog ekrana.
 *
 * Dupli dodir: prvi dodir stiže kao broadcast i widget se na kratko (0,9 s)
 * "naoruža" - svi dodiri tada direktno otvaraju mod za uređivanje.
 * Ako drugi dodir ne stigne, widget se vraća u normalno stanje.
 */
public class PodsetnikWidget extends AppWidgetProvider {
    public static final String ACTION_TAP = "com.podsetnik.action.WIDGET_TAP";
    private static final long DOUBLE_TAP_WINDOW_MS = 900;
    private static final String STATE_PREFS = "widget_state";
    private static final String KEY_LAST_TAP = "last_tap";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, buildViews(context, id));
        manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_TAP.equals(intent.getAction())) {
            onTap(context);
            return;
        }
        super.onReceive(context, intent);
    }

    private void onTap(Context context) {
        final Context c = context.getApplicationContext();
        final SharedPreferences p = c.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE);
        final long now = SystemClock.elapsedRealtime();
        p.edit().putLong(KEY_LAST_TAP, now).commit();
        setArmed(c, true);
        final PendingResult result = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                if (p.getLong(KEY_LAST_TAP, 0) == now) setArmed(c, false);
            } finally {
                result.finish();
            }
        }, DOUBLE_TAP_WINDOW_MS);
    }

    private static void setArmed(Context c, boolean armed) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, PodsetnikWidget.class));
        for (int id : ids) {
            RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_layout);
            applyClicks(c, rv, armed);
            m.partiallyUpdateAppWidget(id, rv);
        }
    }

    static RemoteViews buildViews(Context c, int widgetId) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_layout);

        // Lista zadataka
        Intent svc = new Intent(c, WidgetService.class);
        svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        svc.setData(Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME)));
        rv.setRemoteAdapter(R.id.widget_list, svc);
        rv.setEmptyView(R.id.widget_list, R.id.widget_empty);

        // Izgled: boja i providnost pozadine
        rv.setInt(R.id.widget_bg, "setColorFilter", Appearance.baseColor(c));
        rv.setInt(R.id.widget_bg, "setImageAlpha", Appearance.bgAlpha(c));

        rv.setTextViewText(R.id.widget_count,
                c.getString(R.string.widget_count, TaskStore.get(c).openCount()));

        // Mikrofon u zaglavlju - direktan glasovni unos
        Intent voice = new Intent(c, VoiceActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        rv.setOnClickPendingIntent(R.id.widget_mic, PendingIntent.getActivity(c, 30, voice,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        applyClicks(c, rv, false);
        return rv;
    }

    private static void applyClicks(Context c, RemoteViews rv, boolean armed) {
        PendingIntent template = armed ? editorIntent(c, 10, true) : tapIntent(c, 20, true);
        PendingIntent simple = armed ? editorIntent(c, 11, false) : tapIntent(c, 21, false);
        rv.setPendingIntentTemplate(R.id.widget_list, template);
        rv.setOnClickPendingIntent(R.id.widget_title_area, simple);
        rv.setOnClickPendingIntent(R.id.widget_empty, simple);
    }

    private static int mutability(boolean mutable) {
        if (!mutable) return PendingIntent.FLAG_IMMUTABLE;
        return Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
    }

    private static PendingIntent tapIntent(Context c, int requestCode, boolean mutable) {
        Intent i = new Intent(c, PodsetnikWidget.class).setAction(ACTION_TAP);
        return PendingIntent.getBroadcast(c, requestCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | mutability(mutable));
    }

    private static PendingIntent editorIntent(Context c, int requestCode, boolean mutable) {
        Intent i = new Intent(c, EditorActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, requestCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | mutability(mutable));
    }
}
