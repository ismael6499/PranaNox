package com.nitsutech.prananox.model;

public class DaySummary {
    public final String dayKey;
    public final boolean hasRetention;
    public final boolean hadReset;
    public final int breathSessions;
    public final int breathSeconds;

    public DaySummary(String dayKey, boolean hasRetention, boolean hadReset, int breathSessions, int breathSeconds) {
        this.dayKey = dayKey;
        this.hasRetention = hasRetention;
        this.hadReset = hadReset;
        this.breathSessions = breathSessions;
        this.breathSeconds = breathSeconds;
    }
}
