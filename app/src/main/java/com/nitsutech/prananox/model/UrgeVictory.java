package com.nitsutech.prananox.model;

import org.json.JSONException;
import org.json.JSONObject;

public class UrgeVictory {
    public final long timestampMs;
    public final String dayKey;
    public final int hourOfDay;
    public final String triggerKey;

    public UrgeVictory(long timestampMs, String dayKey, int hourOfDay, String triggerKey) {
        this.timestampMs = timestampMs;
        this.dayKey = dayKey;
        this.hourOfDay = hourOfDay;
        this.triggerKey = triggerKey == null ? "other" : triggerKey;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("ts", timestampMs);
        o.put("day", dayKey);
        o.put("hour", hourOfDay);
        o.put("trigger", triggerKey);
        return o;
    }

    public static UrgeVictory fromJson(JSONObject o) {
        return new UrgeVictory(
                o.optLong("ts", 0L),
                o.optString("day", ""),
                o.optInt("hour", 0),
                o.optString("trigger", "other")
        );
    }
}
