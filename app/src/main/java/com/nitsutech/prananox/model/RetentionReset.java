package com.nitsutech.prananox.model;

import org.json.JSONException;
import org.json.JSONObject;

public class RetentionReset {
    public final long timestampMs;
    public final String dayKey; // yyyy-MM-dd
    public final int streakBefore;
    public final String triggerKey;
    public final String note;

    public RetentionReset(long timestampMs, String dayKey, int streakBefore, String triggerKey, String note) {
        this.timestampMs = timestampMs;
        this.dayKey = dayKey;
        this.streakBefore = streakBefore;
        this.triggerKey = triggerKey;
        this.note = note == null ? "" : note;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("ts", timestampMs);
        obj.put("day", dayKey);
        obj.put("before", streakBefore);
        obj.put("trigger", triggerKey);
        obj.put("note", note);
        return obj;
    }

    public static RetentionReset fromJson(JSONObject obj) {
        return new RetentionReset(
                obj.optLong("ts", 0L),
                obj.optString("day", ""),
                obj.optInt("before", 0),
                obj.optString("trigger", "other"),
                obj.optString("note", "")
        );
    }
}
