package com.podsetnik;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;

/** Osvežava sve postavljene widgete. */
public final class WidgetUpdater {
    private WidgetUpdater() {
    }

    public static void refresh(Context context) {
        Context c = context.getApplicationContext();
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, PodsetnikWidget.class));
        if (ids == null || ids.length == 0) return;
        for (int id : ids) m.updateAppWidget(id, PodsetnikWidget.buildViews(c, id));
        m.notifyAppWidgetViewDataChanged(ids, R.id.widget_list);
    }
}
