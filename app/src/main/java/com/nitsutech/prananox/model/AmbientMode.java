package com.nitsutech.prananox.model;

public enum AmbientMode {
    NONE("none", false),
    BINAURAL_PROGRESSIVE("binaural_progressive", true),
    BINAURAL_ALPHA("binaural_alpha", true),
    BINAURAL_THETA("binaural_theta", true),
    BINAURAL_DELTA("binaural_delta", true),
    BROWN_NOISE("brown_noise", false),
    RAIN("rain", false);

    public final String key;
    public final boolean requiresHeadphones;

    AmbientMode(String key, boolean requiresHeadphones) {
        this.key = key;
        this.requiresHeadphones = requiresHeadphones;
    }

    public static AmbientMode fromKey(String key) {
        for (AmbientMode m : values()) {
            if (m.key.equals(key)) return m;
        }
        return NONE;
    }
}
