package com.nitsutech.prananox.model;

public enum BreathLevel {
    BEGINNER("beginner"),
    INTERMEDIATE("intermediate"),
    ADVANCED("advanced");

    public final String key;

    BreathLevel(String key) {
        this.key = key;
    }

    public static BreathLevel fromKey(String key) {
        for (BreathLevel l : values()) {
            if (l.key.equals(key)) return l;
        }
        return BEGINNER;
    }
}
