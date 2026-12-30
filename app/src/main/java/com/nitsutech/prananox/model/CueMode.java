package com.nitsutech.prananox.model;

public enum CueMode {
    VOICE_GUIDE("voice_guide"),
    HARMONIC("harmonic"),
    BOWL("bowl"),
    BEEPS("beeps"),
    VIBRATE_ONLY("vibrate_only"),
    SILENT("silent");

    public final String key;

    CueMode(String key) {
        this.key = key;
    }

    public static CueMode fromKey(String key) {
        for (CueMode m : values()) {
            if (m.key.equals(key)) return m;
        }
        return VOICE_GUIDE;
    }
}
