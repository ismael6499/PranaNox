package com.nitsutech.prananox.model;

public enum BreathCategory {
    TRANSMUTATION("transmutation", 0xFFF5A623),
    COHERENCE("coherence", 0xFF26C6DA),
    SLEEP("sleep", 0xFF7C83FD),
    REDIRECT("redirect", 0xFF4CAF87);

    public final String key;
    public final int accentColor;

    BreathCategory(String key, int accentColor) {
        this.key = key;
        this.accentColor = accentColor;
    }

    public static BreathCategory fromKey(String key) {
        for (BreathCategory c : values()) {
            if (c.key.equals(key)) return c;
        }
        return COHERENCE;
    }
}
