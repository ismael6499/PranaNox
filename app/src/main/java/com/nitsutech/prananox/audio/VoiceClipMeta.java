package com.nitsutech.prananox.audio;

import java.util.HashMap;
import java.util.Map;

/** Exact clip durations in milliseconds measured by ffprobe for jitter-free sync. */
public final class VoiceClipMeta {
    private static final Map<String, Integer> DUR_MS = new HashMap<>();

    static {
        DUR_MS.put("v_en_f_complete", 2467);
        DUR_MS.put("v_en_f_exhale", 674);
        DUR_MS.put("v_en_f_exhale_left_long", 2456);
        DUR_MS.put("v_en_f_exhale_left_short", 999);
        DUR_MS.put("v_en_f_exhale_right_long", 2231);
        DUR_MS.put("v_en_f_exhale_right_short", 762);
        DUR_MS.put("v_en_f_hold", 813);
        DUR_MS.put("v_en_f_hold_bandha", 1666);
        DUR_MS.put("v_en_f_hold_both_long", 1352);
        DUR_MS.put("v_en_f_hold_empty", 966);
        DUR_MS.put("v_en_f_inhale", 708);
        DUR_MS.put("v_en_f_inhale_left_long", 2117);
        DUR_MS.put("v_en_f_inhale_right_long", 1966);
        DUR_MS.put("v_en_f_left_short", 857);
        DUR_MS.put("v_en_f_prepare", 2459);
        DUR_MS.put("v_en_f_right_short", 670);
        DUR_MS.put("v_en_f_top_up", 967);
        DUR_MS.put("v_en_m_complete", 2096);
        DUR_MS.put("v_en_m_exhale", 594);
        DUR_MS.put("v_en_m_exhale_left_long", 1900);
        DUR_MS.put("v_en_m_exhale_left_short", 1291);
        DUR_MS.put("v_en_m_exhale_right_long", 1844);
        DUR_MS.put("v_en_m_exhale_right_short", 1041);
        DUR_MS.put("v_en_m_hold", 770);
        DUR_MS.put("v_en_m_hold_bandha", 1492);
        DUR_MS.put("v_en_m_hold_both_long", 1603);
        DUR_MS.put("v_en_m_hold_empty", 822);
        DUR_MS.put("v_en_m_inhale", 628);
        DUR_MS.put("v_en_m_inhale_left_long", 1826);
        DUR_MS.put("v_en_m_inhale_right_long", 1723);
        DUR_MS.put("v_en_m_left_short", 1032);
        DUR_MS.put("v_en_m_prepare", 2125);
        DUR_MS.put("v_en_m_right_short", 881);
        DUR_MS.put("v_en_m_top_up", 794);
        DUR_MS.put("v_es_f_complete", 3300);
        DUR_MS.put("v_es_f_exhale", 714);
        DUR_MS.put("v_es_f_exhale_left_long", 2466);
        DUR_MS.put("v_es_f_exhale_left_short", 1235);
        DUR_MS.put("v_es_f_exhale_right_long", 2598);
        DUR_MS.put("v_es_f_exhale_right_short", 1241);
        DUR_MS.put("v_es_f_hold", 1158);
        DUR_MS.put("v_es_f_hold_bandha", 2574);
        DUR_MS.put("v_es_f_hold_both_long", 1941);
        DUR_MS.put("v_es_f_hold_empty", 1100);
        DUR_MS.put("v_es_f_inhale", 672);
        DUR_MS.put("v_es_f_inhale_left_long", 2442);
        DUR_MS.put("v_es_f_inhale_right_long", 2529);
        DUR_MS.put("v_es_f_left_short", 1289);
        DUR_MS.put("v_es_f_prepare", 2446);
        DUR_MS.put("v_es_f_right_short", 1248);
        DUR_MS.put("v_es_f_top_up", 952);
        DUR_MS.put("v_es_m_complete", 2998);
        DUR_MS.put("v_es_m_exhale", 593);
        DUR_MS.put("v_es_m_exhale_left_long", 2133);
        DUR_MS.put("v_es_m_exhale_left_short", 1087);
        DUR_MS.put("v_es_m_exhale_right_long", 2189);
        DUR_MS.put("v_es_m_exhale_right_short", 1058);
        DUR_MS.put("v_es_m_hold", 979);
        DUR_MS.put("v_es_m_hold_bandha", 2362);
        DUR_MS.put("v_es_m_hold_both_long", 1811);
        DUR_MS.put("v_es_m_hold_empty", 920);
        DUR_MS.put("v_es_m_inhale", 540);
        DUR_MS.put("v_es_m_inhale_left_long", 2085);
        DUR_MS.put("v_es_m_inhale_right_long", 2148);
        DUR_MS.put("v_es_m_left_short", 1075);
        DUR_MS.put("v_es_m_prepare", 2177);
        DUR_MS.put("v_es_m_right_short", 1066);
        DUR_MS.put("v_es_m_top_up", 755);
    }

    private VoiceClipMeta() {}

    public static int durationMs(String resName, int fallbackMs) {
        Integer v = DUR_MS.get(resName);
        return v != null ? v : fallbackMs;
    }
}
