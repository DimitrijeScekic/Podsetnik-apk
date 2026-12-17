package com.podsetnik;

import org.json.JSONException;
import org.json.JSONObject;

/** Jedan zadatak / podsetnik. */
public class Task {
    public static final int REPEAT_NONE = 0;
    public static final int REPEAT_ONCE = 1;
    public static final int REPEAT_DAILY = 2;
    public static final int REPEAT_YEARLY = 3;

    public long id;
    public String text = "";
    public boolean done;
    public boolean important;
    public long created;
    public long alarmTime;
    public int alarmRepeat = REPEAT_NONE;

    public boolean hasAlarm() {
        return alarmRepeat != REPEAT_NONE;
    }

    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("text", text);
        o.put("done", done);
        o.put("imp", important);
        o.put("created", created);
        o.put("aTime", alarmTime);
        o.put("aRep", alarmRepeat);
        return o;
    }

    static Task fromJson(JSONObject o) {
        Task t = new Task();
        t.id = o.optLong("id");
        t.text = o.optString("text", "");
        t.done = o.optBoolean("done");
        t.important = o.optBoolean("imp");
        t.created = o.optLong("created");
        t.alarmTime = o.optLong("aTime");
        t.alarmRepeat = o.optInt("aRep", REPEAT_NONE);
        return t;
    }
}
