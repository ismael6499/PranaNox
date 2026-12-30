package com.nitsutech.prananox.data;

import com.nitsutech.prananox.R;
import com.nitsutech.prananox.model.AmbientMode;
import com.nitsutech.prananox.model.BreathCategory;
import com.nitsutech.prananox.model.BreathLevel;
import com.nitsutech.prananox.model.BreathTechnique;
import com.nitsutech.prananox.model.BreathTechnique.TimingPreset;
import com.nitsutech.prananox.model.FlowSequence;
import com.nitsutech.prananox.model.IntentionNeed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TechniqueCatalog {
    public static final String FLOW_QUICK_REDIRECT = "flow_quick_redirect";
    public static final String FLOW_MORNING_TRANSMUTE = "flow_morning_transmute";
    public static final String FLOW_MIDDAY_RESET = "flow_midday_reset";
    public static final String FLOW_DEEP_SLEEP = "flow_deep_sleep";

    public static final String TECH_142_PRANAYAMA = "tech_142_pranayama";
    public static final String TECH_NADI_SHODHANA = "tech_nadi_shodhana";
    public static final String TECH_KAPALABHATI = "tech_kapalabhati";
    public static final String TECH_MULA_BANDHA = "tech_mula_bandha";
    public static final String TECH_BOX = "tech_box";
    public static final String TECH_COHERENCE = "tech_coherence";
    public static final String TECH_PHYS_SIGH = "tech_phys_sigh";
    public static final String TECH_478 = "tech_478";
    public static final String TECH_678 = "tech_678";
    public static final String TECH_711 = "tech_711";
    public static final String TECH_PROGRESSIVE_SLEEP = "tech_progressive_sleep";
    public static final String TECH_EXTENDED_EXHALE = "tech_extended_exhale";
    public static final String TECH_DELTA_DRIFT = "tech_delta_drift";
    public static final String TECH_CUSTOM = "tech_custom";

    private static final List<BreathTechnique> TECHNIQUES = new ArrayList<>();
    private static final Map<String, BreathTechnique> TECHNIQUE_MAP = new LinkedHashMap<>();
    private static final List<FlowSequence> FLOWS = new ArrayList<>();
    private static final Map<String, FlowSequence> FLOW_MAP = new LinkedHashMap<>();
    private static final List<IntentionNeed> INTENTIONS = new ArrayList<>();

    static {
        addTech(new BreathTechnique(
                TECH_142_PRANAYAMA,
                BreathCategory.TRANSMUTATION,
                R.string.tech_142_title,
                R.string.tech_142_sub,
                R.string.tag_transmute_energy,
                R.string.tod_morning,
                R.string.tech_142_purpose,
                R.string.tech_142_when,
                R.string.posture_seated_spine,
                R.string.tip_mula_upward,
                R.string.safety_long_hold,
                R.drawable.ic_flame,
                true, false, false, false,
                AmbientMode.BINAURAL_ALPHA,
                new TimingPreset(3f, 0f, 6f, 6f, 0f, 10),
                new TimingPreset(4f, 0f, 12f, 8f, 0f, 10),
                new TimingPreset(4f, 0f, 16f, 8f, 0f, 10)
        ));

        addTech(new BreathTechnique(
                TECH_NADI_SHODHANA,
                BreathCategory.TRANSMUTATION,
                R.string.tech_nadi_title,
                R.string.tech_nadi_sub,
                R.string.tag_balance_mind,
                R.string.tod_anytime,
                R.string.tech_nadi_purpose,
                R.string.tech_nadi_when,
                R.string.posture_vishnu_mudra,
                R.string.tip_nadi_balance,
                R.string.safety_gentle,
                R.drawable.ic_balance,
                true, true, false, false,
                AmbientMode.BINAURAL_ALPHA,
                new TimingPreset(4f, 0f, 2f, 4f, 0f, 12),
                new TimingPreset(4f, 0f, 4f, 6f, 0f, 12),
                new TimingPreset(4f, 0f, 8f, 8f, 0f, 12)
        ));

        addTech(new BreathTechnique(
                TECH_MULA_BANDHA,
                BreathCategory.TRANSMUTATION,
                R.string.tech_mula_title,
                R.string.tech_mula_sub,
                R.string.tag_redirect_upward,
                R.string.tod_morning_any,
                R.string.tech_mula_purpose,
                R.string.tech_mula_when,
                R.string.posture_seated_spine,
                R.string.tip_mula_microcosmic,
                R.string.safety_bandha_soft,
                R.drawable.ic_arrow_up,
                true, false, false, false,
                AmbientMode.NONE,
                new TimingPreset(4f, 0f, 4f, 6f, 2f, 10),
                new TimingPreset(5f, 0f, 6f, 7f, 2f, 12),
                new TimingPreset(6f, 0f, 8f, 8f, 4f, 12)
        ));

        addTech(new BreathTechnique(
                TECH_KAPALABHATI,
                BreathCategory.TRANSMUTATION,
                R.string.tech_kapala_title,
                R.string.tech_kapala_sub,
                R.string.tag_activate_body,
                R.string.tod_morning,
                R.string.tech_kapala_purpose,
                R.string.tech_kapala_when,
                R.string.posture_seated_spine,
                R.string.tip_kapala_belly,
                R.string.safety_kapala,
                R.drawable.ic_bolt,
                false, false, false, false,
                AmbientMode.NONE,
                new TimingPreset(1.2f, 0f, 0f, 0.8f, 0f, 20),
                new TimingPreset(1.0f, 0f, 0f, 0.6f, 0f, 30),
                new TimingPreset(0.8f, 0f, 0f, 0.5f, 0f, 40)
        ));

        addTech(new BreathTechnique(
                TECH_BOX,
                BreathCategory.COHERENCE,
                R.string.tech_box_title,
                R.string.tech_box_sub,
                R.string.tag_steady_focus,
                R.string.tod_anytime,
                R.string.tech_box_purpose,
                R.string.tech_box_when,
                R.string.posture_any_upright,
                R.string.tip_box_steady,
                R.string.safety_gentle,
                R.drawable.ic_box_breath,
                false, false, false, false,
                AmbientMode.NONE,
                new TimingPreset(4f, 0f, 4f, 4f, 4f, 12),
                new TimingPreset(5f, 0f, 5f, 5f, 5f, 12),
                new TimingPreset(6f, 0f, 6f, 6f, 6f, 10)
        ));

        addTech(new BreathTechnique(
                TECH_COHERENCE,
                BreathCategory.COHERENCE,
                R.string.tech_coh_title,
                R.string.tech_coh_sub,
                R.string.tag_calm_flow,
                R.string.tod_anytime,
                R.string.tech_coh_purpose,
                R.string.tech_coh_when,
                R.string.posture_any_relaxed,
                R.string.tip_heart_focus,
                R.string.safety_gentle,
                R.drawable.ic_wave,
                false, false, false, false,
                AmbientMode.BINAURAL_ALPHA,
                new TimingPreset(5f, 0f, 0f, 5f, 0f, 24),
                new TimingPreset(5.5f, 0f, 0f, 5.5f, 0f, 28),
                new TimingPreset(6f, 0f, 0f, 6f, 0f, 30)
        ));

        addTech(new BreathTechnique(
                TECH_CUSTOM,
                BreathCategory.COHERENCE,
                R.string.tech_custom_title,
                R.string.tech_custom_sub,
                R.string.tag_custom_rhythm,
                R.string.tod_anytime,
                R.string.tech_custom_purpose,
                R.string.tech_custom_when,
                R.string.posture_any_relaxed,
                R.string.tip_custom_edit,
                R.string.safety_gentle,
                R.drawable.ic_settings,
                true, false, false, false,
                AmbientMode.NONE,
                new TimingPreset(6f, 0f, 8f, 7f, 0f, 10),
                new TimingPreset(6f, 0f, 7f, 8f, 0f, 10),
                new TimingPreset(4f, 0f, 8f, 7f, 0f, 12)
        ));

        addTech(new BreathTechnique(
                TECH_PHYS_SIGH,
                BreathCategory.REDIRECT,
                R.string.tech_sigh_title,
                R.string.tech_sigh_sub,
                R.string.tag_stop_urge,
                R.string.tod_urgent,
                R.string.tech_sigh_purpose,
                R.string.tech_sigh_when,
                R.string.posture_any_relaxed,
                R.string.tip_sigh_release,
                R.string.safety_gentle,
                R.drawable.ic_shield,
                true, false, false, false,
                AmbientMode.NONE,
                new TimingPreset(2.5f, 1.5f, 0f, 6f, 0f, 8),
                new TimingPreset(2.5f, 1.5f, 1f, 7f, 0f, 10),
                new TimingPreset(3f, 1.5f, 2f, 8f, 0f, 12)
        ));

        addTech(new BreathTechnique(
                TECH_478,
                BreathCategory.SLEEP,
                R.string.tech_478_title,
                R.string.tech_478_sub,
                R.string.tag_fall_asleep,
                R.string.tod_bedtime,
                R.string.tech_478_purpose,
                R.string.tech_478_when,
                R.string.posture_lying_or_seated,
                R.string.tip_tongue_roof,
                R.string.safety_sleep,
                R.drawable.ic_moon,
                false, false, false, false,
                AmbientMode.BINAURAL_PROGRESSIVE,
                new TimingPreset(4f, 0f, 5f, 6f, 0f, 10),
                new TimingPreset(4f, 0f, 7f, 8f, 0f, 10),
                new TimingPreset(4f, 0f, 7f, 8f, 2f, 12)
        ));

        addTech(new BreathTechnique(
                TECH_678,
                BreathCategory.SLEEP,
                R.string.tech_678_title,
                R.string.tech_678_sub,
                R.string.tag_deep_sleep,
                R.string.tod_bedtime,
                R.string.tech_678_purpose,
                R.string.tech_678_when,
                R.string.posture_lying_dark,
                R.string.tip_tongue_roof,
                R.string.safety_sleep,
                R.drawable.ic_moon,
                false, false, false, false,
                AmbientMode.BINAURAL_PROGRESSIVE,
                new TimingPreset(5f, 0f, 6f, 7f, 0f, 8),
                new TimingPreset(6f, 0f, 7f, 8f, 0f, 10),
                new TimingPreset(6f, 0f, 8f, 9f, 0f, 10)
        ));

        addTech(new BreathTechnique(
                TECH_711,
                BreathCategory.SLEEP,
                R.string.tech_711_title,
                R.string.tech_711_sub,
                R.string.tag_anxiety_sleep,
                R.string.tod_evening,
                R.string.tech_711_purpose,
                R.string.tech_711_when,
                R.string.posture_lying_or_seated,
                R.string.tip_711_smooth,
                R.string.safety_sleep,
                R.drawable.ic_wave,
                false, false, false, false,
                AmbientMode.BROWN_NOISE,
                new TimingPreset(5f, 0f, 0f, 8f, 0f, 12),
                new TimingPreset(7f, 0f, 0f, 11f, 0f, 12),
                new TimingPreset(8f, 0f, 0f, 12f, 0f, 12)
        ));

        addTech(new BreathTechnique(
                TECH_PROGRESSIVE_SLEEP,
                BreathCategory.SLEEP,
                R.string.tech_prog_title,
                R.string.tech_prog_sub,
                R.string.tag_drift_sleep,
                R.string.tod_bedtime,
                R.string.tech_prog_purpose,
                R.string.tech_prog_when,
                R.string.posture_lying_dark,
                R.string.tip_prog_let_go,
                R.string.safety_sleep,
                R.drawable.ic_moon,
                false, false, true, false,
                AmbientMode.BINAURAL_PROGRESSIVE,
                new TimingPreset(4f, 0f, 1f, 7f, 0f, 18),
                new TimingPreset(4f, 0f, 2f, 8f, 0f, 24),
                new TimingPreset(4.5f, 0f, 4f, 9f, 0f, 28)
        ));

        addTech(new BreathTechnique(
                TECH_EXTENDED_EXHALE,
                BreathCategory.SLEEP,
                R.string.tech_ext_title,
                R.string.tech_ext_sub,
                R.string.tag_gentle_calm,
                R.string.tod_evening,
                R.string.tech_ext_purpose,
                R.string.tech_ext_when,
                R.string.posture_lying_or_seated,
                R.string.tip_ext_exhale,
                R.string.safety_sleep,
                R.drawable.ic_wave,
                false, false, false, false,
                AmbientMode.BROWN_NOISE,
                new TimingPreset(3f, 0f, 0f, 6f, 0f, 18),
                new TimingPreset(4f, 0f, 0f, 8f, 0f, 20),
                new TimingPreset(5f, 0f, 0f, 10f, 0f, 20)
        ));

        addTech(new BreathTechnique(
                TECH_DELTA_DRIFT,
                BreathCategory.SLEEP,
                R.string.tech_drift_title,
                R.string.tech_drift_sub,
                R.string.tag_binaural_sleep,
                R.string.tod_bedtime,
                R.string.tech_drift_purpose,
                R.string.tech_drift_when,
                R.string.posture_lying_dark,
                R.string.tip_drift_headphones,
                R.string.safety_sleep,
                R.drawable.ic_headphones,
                false, false, false, true,
                AmbientMode.BINAURAL_PROGRESSIVE,
                new TimingPreset(4f, 0f, 0f, 6f, 0f, 90),   // ~15 min
                new TimingPreset(4f, 0f, 0f, 6f, 0f, 150),  // ~25 min
                new TimingPreset(4f, 0f, 0f, 6f, 0f, 240)   // ~40 min
        ));

        addFlow(new FlowSequence(
                FLOW_QUICK_REDIRECT,
                BreathCategory.REDIRECT,
                R.string.flow_redirect_title,
                R.string.flow_redirect_sub,
                R.string.flow_redirect_desc,
                R.drawable.ic_shield,
                AmbientMode.NONE,
                false,
                Arrays.asList(
                        new FlowSequence.Step(TECH_PHYS_SIGH, 60, BreathLevel.BEGINNER),
                        new FlowSequence.Step(TECH_MULA_BANDHA, 60, BreathLevel.BEGINNER)
                )
        ));

        addFlow(new FlowSequence(
                FLOW_MORNING_TRANSMUTE,
                BreathCategory.TRANSMUTATION,
                R.string.flow_morning_title,
                R.string.flow_morning_sub,
                R.string.flow_morning_desc,
                R.drawable.ic_flame,
                AmbientMode.BINAURAL_ALPHA,
                false,
                Arrays.asList(
                        new FlowSequence.Step(TECH_KAPALABHATI, 60, BreathLevel.BEGINNER),
                        new FlowSequence.Step(TECH_142_PRANAYAMA, 240, BreathLevel.INTERMEDIATE),
                        new FlowSequence.Step(TECH_COHERENCE, 120, BreathLevel.BEGINNER)
                )
        ));

        addFlow(new FlowSequence(
                FLOW_MIDDAY_RESET,
                BreathCategory.COHERENCE,
                R.string.flow_midday_title,
                R.string.flow_midday_sub,
                R.string.flow_midday_desc,
                R.drawable.ic_balance,
                AmbientMode.NONE,
                false,
                Arrays.asList(
                        new FlowSequence.Step(TECH_NADI_SHODHANA, 180, BreathLevel.BEGINNER),
                        new FlowSequence.Step(TECH_BOX, 180, BreathLevel.BEGINNER)
                )
        ));

        addFlow(new FlowSequence(
                FLOW_DEEP_SLEEP,
                BreathCategory.SLEEP,
                R.string.flow_sleep_title,
                R.string.flow_sleep_sub,
                R.string.flow_sleep_desc,
                R.drawable.ic_moon,
                AmbientMode.BINAURAL_PROGRESSIVE,
                true,
                Arrays.asList(
                        new FlowSequence.Step(TECH_NADI_SHODHANA, 150, BreathLevel.BEGINNER),
                        new FlowSequence.Step(TECH_478, 240, BreathLevel.INTERMEDIATE),
                        new FlowSequence.Step(TECH_PROGRESSIVE_SLEEP, 480, BreathLevel.INTERMEDIATE)
                )
        ));

        INTENTIONS.add(new IntentionNeed(
                "need_transmute", BreathCategory.REDIRECT,
                R.string.need_transmute, R.string.need_transmute_why,
                R.drawable.ic_shield,
                FLOW_QUICK_REDIRECT, true,
                TECH_MULA_BANDHA, false
        ));
        INTENTIONS.add(new IntentionNeed(
                "need_energy", BreathCategory.TRANSMUTATION,
                R.string.need_energy, R.string.need_energy_why,
                R.drawable.ic_flame,
                FLOW_MORNING_TRANSMUTE, true,
                TECH_142_PRANAYAMA, false
        ));
        INTENTIONS.add(new IntentionNeed(
                "need_anxiety", BreathCategory.COHERENCE,
                R.string.need_anxiety, R.string.need_anxiety_why,
                R.drawable.ic_wave,
                TECH_711, false,
                TECH_PHYS_SIGH, false
        ));
        INTENTIONS.add(new IntentionNeed(
                "need_clarity", BreathCategory.COHERENCE,
                R.string.need_clarity, R.string.need_clarity_why,
                R.drawable.ic_balance,
                TECH_NADI_SHODHANA, false,
                TECH_BOX, false
        ));
        INTENTIONS.add(new IntentionNeed(
                "need_wind_down", BreathCategory.SLEEP,
                R.string.need_wind_down, R.string.need_wind_down_why,
                R.drawable.ic_moon,
                TECH_478, false,
                TECH_678, false
        ));
        INTENTIONS.add(new IntentionNeed(
                "need_deep_sleep", BreathCategory.SLEEP,
                R.string.need_deep_sleep, R.string.need_deep_sleep_why,
                R.drawable.ic_headphones,
                FLOW_DEEP_SLEEP, true,
                TECH_DELTA_DRIFT, false
        ));
    }

    private TechniqueCatalog() {}

    private static void addTech(BreathTechnique t) {
        TECHNIQUES.add(t);
        TECHNIQUE_MAP.put(t.id, t);
    }

    private static void addFlow(FlowSequence f) {
        FLOWS.add(f);
        FLOW_MAP.put(f.id, f);
    }

    public static List<BreathTechnique> getTechniques() {
        return Collections.unmodifiableList(TECHNIQUES);
    }

    public static BreathTechnique getTechnique(String id) {
        return TECHNIQUE_MAP.get(id);
    }

    public static List<FlowSequence> getFlows() {
        return Collections.unmodifiableList(FLOWS);
    }

    public static FlowSequence getFlow(String id) {
        return FLOW_MAP.get(id);
    }

    public static List<IntentionNeed> getIntentions() {
        return Collections.unmodifiableList(INTENTIONS);
    }

    public static boolean isFlowId(String id) {
        return FLOW_MAP.containsKey(id);
    }

    public static int getTitleResForId(String id) {
        FlowSequence f = FLOW_MAP.get(id);
        if (f != null) return f.titleRes;
        BreathTechnique t = TECHNIQUE_MAP.get(id);
        if (t != null) return t.titleRes;
        return R.string.app_name;
    }

    public static int getIconResForId(String id) {
        FlowSequence f = FLOW_MAP.get(id);
        if (f != null) return f.iconRes;
        BreathTechnique t = TECHNIQUE_MAP.get(id);
        if (t != null) return t.iconRes;
        return R.drawable.ic_wave;
    }

    public static BreathCategory getCategoryForId(String id) {
        FlowSequence f = FLOW_MAP.get(id);
        if (f != null) return f.category;
        BreathTechnique t = TECHNIQUE_MAP.get(id);
        if (t != null) return t.category;
        return BreathCategory.COHERENCE;
    }
}
