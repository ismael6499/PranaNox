package com.nitsutech.prananox.model;

public enum VoiceTimingMode {
    PRE_CUE("pre_cue"),
    PAUSE_GAP("pause_gap"),
    IMMEDIATE("immediate");

    public final String key;

    VoiceTimingMode(String key) {
        this.key = key;
    }

    public static VoiceTimingMode fromKey(String key) {
        for (VoiceTimingMode m : values()) {
            if (m.key.equals(key)) return m;
        }
        return PRE_CUE;
    }
}
