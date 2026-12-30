package com.nitsutech.prananox.model;

import org.json.JSONException;
import org.json.JSONObject;

public class SessionRecord {
    public final long timestampMs;
    public final String dayKey; // yyyy-MM-dd
    public final String itemId;
    public final boolean isFlow;
    public final String categoryKey;
    public final int durationSec;
    public final int roundsCompleted;
    public final int preScore;  // 0 if skipped, 1..5
    public final int postScore; // 0 if skipped, 1..5

    public SessionRecord(long timestampMs, String dayKey, String itemId, boolean isFlow,
                         String categoryKey, int durationSec, int roundsCompleted,
                         int preScore, int postScore) {
        this.timestampMs = timestampMs;
        this.dayKey = dayKey;
        this.itemId = itemId;
        this.isFlow = isFlow;
        this.categoryKey = categoryKey;
        this.durationSec = durationSec;
        this.roundsCompleted = roundsCompleted;
        this.preScore = preScore;
        this.postScore = postScore;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("ts", timestampMs);
        obj.put("day", dayKey);
        obj.put("id", itemId);
        obj.put("flow", isFlow);
        obj.put("cat", categoryKey);
        obj.put("dur", durationSec);
        obj.put("rounds", roundsCompleted);
        obj.put("pre", preScore);
        obj.put("post", postScore);
        return obj;
    }

    public static SessionRecord fromJson(JSONObject obj) {
        return new SessionRecord(
                obj.optLong("ts", 0L),
                obj.optString("day", ""),
                obj.optString("id", ""),
                obj.optBoolean("flow", false),
                obj.optString("cat", BreathCategory.COHERENCE.key),
                obj.optInt("dur", 0),
                obj.optInt("rounds", 0),
                obj.optInt("pre", 0),
                obj.optInt("post", 0)
        );
    }
}
