package com.podsetnik;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/** Čuva zadatke i podešavanja liste (SharedPreferences, JSON). */
public class TaskStore {
    static final String PREFS = "podsetnik";
    private static final String KEY_TASKS = "tasks";
    private static final String KEY_NEXT_ID = "next_id";
    private static final String KEY_SORT = "sort_importance";
    private static final String KEY_HIDE = "hide_done";

    private static TaskStore instance;

    private final Context app;
    private final SharedPreferences prefs;

    private TaskStore(Context c) {
        app = c.getApplicationContext();
        prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized TaskStore get(Context c) {
        if (instance == null) instance = new TaskStore(c);
        return instance;
    }

    public synchronized List<Task> all() {
        List<Task> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_TASKS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                list.add(Task.fromJson(arr.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
        }
        return list;
    }

    private void saveAll(List<Task> list) {
        JSONArray arr = new JSONArray();
        for (Task t : list) {
            try {
                arr.put(t.toJson());
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString(KEY_TASKS, arr.toString()).commit();
        WidgetUpdater.refresh(app);
    }

    public synchronized Task add(String text, boolean important) {
        List<Task> list = all();
        Task t = new Task();
        t.id = prefs.getLong(KEY_NEXT_ID, 1);
        prefs.edit().putLong(KEY_NEXT_ID, t.id + 1).commit();
        t.text = text;
        t.important = important;
        t.created = System.currentTimeMillis();
        list.add(t);
        saveAll(list);
        return t;
    }

    /** Vraća obrisan zadatak (opcija "Vrati"). */
    public synchronized void insert(Task t) {
        List<Task> list = all();
        list.add(t);
        saveAll(list);
        if (t.hasAlarm()) AlarmScheduler.schedule(app, t);
    }

    public synchronized Task find(long id) {
        for (Task t : all()) if (t.id == id) return t;
        return null;
    }

    public synchronized void update(Task u) {
        List<Task> list = all();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == u.id) {
                list.set(i, u);
                break;
            }
        }
        saveAll(list);
    }

    public synchronized void delete(long id) {
        List<Task> list = all();
        Iterator<Task> it = list.iterator();
        while (it.hasNext()) if (it.next().id == id) it.remove();
        AlarmScheduler.cancel(app, id);
        saveAll(list);
    }

    public synchronized void deleteDone() {
        List<Task> list = all();
        Iterator<Task> it = list.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            if (t.done) {
                AlarmScheduler.cancel(app, t.id);
                it.remove();
            }
        }
        saveAll(list);
    }

    public synchronized void deleteAll() {
        for (Task t : all()) AlarmScheduler.cancel(app, t.id);
        saveAll(new ArrayList<>());
    }

    public synchronized void toggleDone(long id) {
        Task t = find(id);
        if (t == null) return;
        t.done = !t.done;
        update(t);
    }

    public synchronized void toggleImportant(long id) {
        Task t = find(id);
        if (t == null) return;
        t.important = !t.important;
        update(t);
    }

    /** Lista za prikaz: filtrirana (skriveni završeni) i sortirana. */
    public synchronized List<Task> visible() {
        List<Task> list = all();
        if (hideDone()) {
            Iterator<Task> it = list.iterator();
            while (it.hasNext()) if (it.next().done) it.remove();
        }
        final boolean byImportance = sortByImportance();
        Collections.sort(list, (a, b) -> {
            if (byImportance && a.important != b.important) return a.important ? -1 : 1;
            return Long.compare(a.created, b.created);
        });
        return list;
    }

    public int openCount() {
        int n = 0;
        for (Task t : all()) if (!t.done) n++;
        return n;
    }

    public boolean sortByImportance() {
        return prefs.getBoolean(KEY_SORT, false);
    }

    public void setSortByImportance(boolean v) {
        prefs.edit().putBoolean(KEY_SORT, v).commit();
        WidgetUpdater.refresh(app);
    }

    public boolean hideDone() {
        return prefs.getBoolean(KEY_HIDE, false);
    }

    public void setHideDone(boolean v) {
        prefs.edit().putBoolean(KEY_HIDE, v).commit();
        WidgetUpdater.refresh(app);
    }
}
