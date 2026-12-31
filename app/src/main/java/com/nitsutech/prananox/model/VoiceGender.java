package com.nitsutech.prananox.model;

public enum VoiceGender {
    FEMALE("f"),
    MALE("m");

    public final String key;

    VoiceGender(String key) {
        this.key = key;
    }

    public static VoiceGender fromKey(String key) {
        return "m".equals(key) ? MALE : FEMALE;
    }
}
