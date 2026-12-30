package com.nitsutech.prananox.model;

public class BreathTechnique {
    public static class TimingPreset {
        public final float inhaleSec;
        public final float inhaleTopUpSec;
        public final float holdFullSec;
        public final float exhaleSec;
        public final float holdEmptySec;
        public final int defaultRounds;

        public TimingPreset(float inhaleSec, float inhaleTopUpSec, float holdFullSec,
                            float exhaleSec, float holdEmptySec, int defaultRounds) {
            this.inhaleSec = inhaleSec;
            this.inhaleTopUpSec = inhaleTopUpSec;
            this.holdFullSec = holdFullSec;
            this.exhaleSec = exhaleSec;
            this.holdEmptySec = holdEmptySec;
            this.defaultRounds = defaultRounds;
        }

        public float cycleSeconds() {
            return inhaleSec + inhaleTopUpSec + holdFullSec + exhaleSec + holdEmptySec;
        }

        public int totalDurationSec() {
            return Math.max(1, Math.round(cycleSeconds() * defaultRounds));
        }

        public String ratioLabel() {
            StringBuilder sb = new StringBuilder();
            sb.append(formatNum(inhaleSec));
            if (inhaleTopUpSec > 0f) {
                sb.append("+").append(formatNum(inhaleTopUpSec));
            }
            sb.append("-").append(formatNum(holdFullSec));
            sb.append("-").append(formatNum(exhaleSec));
            if (holdEmptySec > 0f) {
                sb.append("-").append(formatNum(holdEmptySec));
            }
            return sb.toString();
        }

        private String formatNum(float v) {
            if (Math.abs(v - Math.round(v)) < 0.05f) {
                return String.valueOf(Math.round(v));
            }
            return String.format(java.util.Locale.US, "%.1f", v);
        }
    }

    public final String id;
    public final BreathCategory category;
    public final int titleRes;
    public final int subtitleRes;
    public final int bestForRes;
    public final int timeOfDayRes;
    public final int purposeRes;
    public final int whenToUseRes;
    public final int postureRes;
    public final int bandhaTipRes;
    public final int safetyRes;
    public final int iconRes;
    public final boolean supportsBandha;
    public final boolean alternateNostril;
    public final boolean progressiveSlowdown;
    public final boolean isSleepDrift;
    public final AmbientMode defaultAmbient;
    public final TimingPreset beginner;
    public final TimingPreset intermediate;
    public final TimingPreset advanced;

    public BreathTechnique(String id, BreathCategory category,
                           int titleRes, int subtitleRes, int bestForRes, int timeOfDayRes,
                           int purposeRes,
                           int whenToUseRes, int postureRes, int bandhaTipRes, int safetyRes,
                           int iconRes, boolean supportsBandha, boolean alternateNostril,
                           boolean progressiveSlowdown, boolean isSleepDrift,
                           AmbientMode defaultAmbient,
                           TimingPreset beginner, TimingPreset intermediate, TimingPreset advanced) {
        this.id = id;
        this.category = category;
        this.titleRes = titleRes;
        this.subtitleRes = subtitleRes;
        this.bestForRes = bestForRes;
        this.timeOfDayRes = timeOfDayRes;
        this.purposeRes = purposeRes;
        this.whenToUseRes = whenToUseRes;
        this.postureRes = postureRes;
        this.bandhaTipRes = bandhaTipRes;
        this.safetyRes = safetyRes;
        this.iconRes = iconRes;
        this.supportsBandha = supportsBandha;
        this.alternateNostril = alternateNostril;
        this.progressiveSlowdown = progressiveSlowdown;
        this.isSleepDrift = isSleepDrift;
        this.defaultAmbient = defaultAmbient;
        this.beginner = beginner;
        this.intermediate = intermediate;
        this.advanced = advanced;
    }

    public TimingPreset getPreset(BreathLevel level) {
        if (level == BreathLevel.INTERMEDIATE) return intermediate;
        if (level == BreathLevel.ADVANCED) return advanced;
        return beginner;
    }
}
