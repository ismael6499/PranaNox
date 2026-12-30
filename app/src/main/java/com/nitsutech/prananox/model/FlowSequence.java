package com.nitsutech.prananox.model;

import java.util.List;

public class FlowSequence {
    public static class Step {
        public final String techniqueId;
        public final int durationSec;
        public final BreathLevel suggestedLevel;

        public Step(String techniqueId, int durationSec, BreathLevel suggestedLevel) {
            this.techniqueId = techniqueId;
            this.durationSec = durationSec;
            this.suggestedLevel = suggestedLevel;
        }
    }

    public final String id;
    public final BreathCategory category;
    public final int titleRes;
    public final int subtitleRes;
    public final int descriptionRes;
    public final int iconRes;
    public final AmbientMode defaultAmbient;
    public final boolean autoNightMode;
    public final List<Step> steps;

    public FlowSequence(String id, BreathCategory category, int titleRes, int subtitleRes,
                        int descriptionRes, int iconRes, AmbientMode defaultAmbient,
                        boolean autoNightMode, List<Step> steps) {
        this.id = id;
        this.category = category;
        this.titleRes = titleRes;
        this.subtitleRes = subtitleRes;
        this.descriptionRes = descriptionRes;
        this.iconRes = iconRes;
        this.defaultAmbient = defaultAmbient;
        this.autoNightMode = autoNightMode;
        this.steps = steps;
    }

    public int totalDurationSec() {
        int sum = 0;
        for (Step s : steps) {
            sum += s.durationSec;
        }
        return sum;
    }
}
