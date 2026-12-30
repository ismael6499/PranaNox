package com.nitsutech.prananox.model;

public class IntentionNeed {
    public final String id;
    public final BreathCategory category;
    public final int chipLabelRes;
    public final int whyRes;
    public final int iconRes;
    public final String primaryItemId;
    public final boolean primaryIsFlow;
    public final String altItemId;
    public final boolean altIsFlow;

    public IntentionNeed(String id, BreathCategory category, int chipLabelRes, int whyRes,
                         int iconRes, String primaryItemId, boolean primaryIsFlow,
                         String altItemId, boolean altIsFlow) {
        this.id = id;
        this.category = category;
        this.chipLabelRes = chipLabelRes;
        this.whyRes = whyRes;
        this.iconRes = iconRes;
        this.primaryItemId = primaryItemId;
        this.primaryIsFlow = primaryIsFlow;
        this.altItemId = altItemId;
        this.altIsFlow = altIsFlow;
    }
}
