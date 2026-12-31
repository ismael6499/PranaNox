package com.nitsutech.prananox.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.nitsutech.prananox.model.AmbientMode;
import com.nitsutech.prananox.model.BreathLevel;
import com.nitsutech.prananox.model.BreathTechnique;
import com.nitsutech.prananox.model.BreathTechnique.TimingPreset;
import com.nitsutech.prananox.model.CueMode;
import com.nitsutech.prananox.model.DaySummary;
import com.nitsutech.prananox.model.RetentionReset;
import com.nitsutech.prananox.model.SessionRecord;
import com.nitsutech.prananox.model.UrgeVictory;
import com.nitsutech.prananox.model.VoiceGender;
import com.nitsutech.prananox.model.VoiceTimingMode;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class PranaRepository {
    public static final int MAX_PINNED = 5;
    private static final String PREF_NAME = "prananox_store";

    private static final String KEY_PINNED = "pinned_ids";
    private static final String KEY_SESSIONS = "sessions_json";
    private static final String KEY_RESETS = "resets_json";
    private static final String KEY_RETENTION_START = "retention_start_ms";
    private static final String KEY_RETENTION_BEST = "retention_best_days";
    private static final String KEY_CUSTOM_PREFIX = "custom_tech_";
    private static final String KEY_LEVEL_PREFIX = "level_tech_";
    private static final String KEY_RAMP_UP = "ramp_up_enabled";
    private static final String KEY_CUE_MODE = "cue_mode";
    private static final String KEY_AMBIENT_MODE = "ambient_mode";
    private static final String KEY_CUE_VOL = "cue_volume";
    private static final String KEY_AMBIENT_VOL = "ambient_volume";
    private static final String KEY_HAPTICS = "haptics_enabled";
    private static final String KEY_BANDHA_CUE = "bandha_cue_enabled";
    private static final String KEY_AUTO_NIGHT = "auto_night_sleep";
    private static final String KEY_AUTO_DIM = "auto_dim_sleep";
    private static final String KEY_LANG = "language_mode";
    private static final String KEY_PIN_HASH = "lock_pin_hash";
    private static final String KEY_LOCK_BIOMETRIC = "lock_biometric";
    private static final String KEY_CHECKIN_PROMPT = "checkin_prompt";
    private static final String KEY_VOICE_GENDER = "voice_gender";
    private static final String KEY_VOICE_TIMING = "voice_timing_mode";
    private static final String KEY_PREPARE_ENABLED = "prepare_countdown";
    private static final String KEY_MY_WHY = "my_why_text";
    private static final String KEY_URGE_VICTORIES = "urge_victories_json";

    private static volatile PranaRepository instance;
    private final SharedPreferences prefs;

    private PranaRepository(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        ensureDefaults();
    }

    public static PranaRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (PranaRepository.class) {
                if (instance == null) {
                    instance = new PranaRepository(context);
                }
            }
        }
        return instance;
    }

    private void ensureDefaults() {
        if (!prefs.contains(KEY_RETENTION_START)) {
            prefs.edit().putLong(KEY_RETENTION_START, System.currentTimeMillis()).apply();
        }
        if (!prefs.contains(KEY_PINNED)) {
            List<String> defaults = new ArrayList<>();
            defaults.add(TechniqueCatalog.TECH_142_PRANAYAMA);
            defaults.add(TechniqueCatalog.TECH_478);
            defaults.add(TechniqueCatalog.TECH_NADI_SHODHANA);
            savePinnedIds(defaults);
        }
    }

    public static String dayKeyForMs(long ms) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(ms));
    }

    public static long startOfDayMs(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    // --- Pinned Favorites (WhatsApp-style top strip, max 5) ---
    public List<String> getPinnedIds() {
        String raw = prefs.getString(KEY_PINNED, "[]");
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length() && out.size() < MAX_PINNED; i++) {
                String id = arr.optString(i, "");
                if (!id.isEmpty() && (TechniqueCatalog.getTechnique(id) != null || TechniqueCatalog.getFlow(id) != null)) {
                    out.add(id);
                }
            }
        } catch (JSONException ignored) {}
        return out;
    }

    public void savePinnedIds(List<String> ids) {
        JSONArray arr = new JSONArray();
        int count = 0;
        for (String id : ids) {
            if (count >= MAX_PINNED) break;
            if (id != null && !id.isEmpty()) {
                arr.put(id);
                count++;
            }
        }
        prefs.edit().putString(KEY_PINNED, arr.toString()).apply();
    }

    public boolean isPinned(String id) {
        return getPinnedIds().contains(id);
    }

    public enum PinResult { PINNED, UNPINNED, LIMIT_REACHED }

    public PinResult togglePin(String id) {
        List<String> list = getPinnedIds();
        if (list.contains(id)) {
            list.remove(id);
            savePinnedIds(list);
            return PinResult.UNPINNED;
        }
        if (list.size() >= MAX_PINNED) {
            return PinResult.LIMIT_REACHED;
        }
        list.add(id);
        savePinnedIds(list);
        return PinResult.PINNED;
    }

    public void movePinned(int from, int to) {
        List<String> list = getPinnedIds();
        if (from < 0 || to < 0 || from >= list.size() || to >= list.size() || from == to) return;
        String item = list.remove(from);
        list.add(to, item);
        savePinnedIds(list);
    }

    // --- Technique Levels & Custom Timings ---
    public BreathLevel getLevelForTech(String techId) {
        return BreathLevel.fromKey(prefs.getString(KEY_LEVEL_PREFIX + techId, BreathLevel.BEGINNER.key));
    }

    public void setLevelForTech(String techId, BreathLevel level) {
        prefs.edit()
                .putString(KEY_LEVEL_PREFIX + techId, level.key)
                .remove(KEY_CUSTOM_PREFIX + techId)
                .apply();
    }

    public TimingPreset getEffectiveTiming(BreathTechnique tech) {
        String raw = prefs.getString(KEY_CUSTOM_PREFIX + tech.id, null);
        if (raw != null) {
            try {
                JSONObject o = new JSONObject(raw);
                return new TimingPreset(
                        (float) o.optDouble("in", tech.beginner.inhaleSec),
                        (float) o.optDouble("top", tech.beginner.inhaleTopUpSec),
                        (float) o.optDouble("hf", tech.beginner.holdFullSec),
                        (float) o.optDouble("ex", tech.beginner.exhaleSec),
                        (float) o.optDouble("he", tech.beginner.holdEmptySec),
                        Math.max(1, o.optInt("rounds", tech.beginner.defaultRounds))
                );
            } catch (JSONException ignored) {}
        }
        return tech.getPreset(getLevelForTech(tech.id));
    }

    public void saveCustomTiming(String techId, TimingPreset preset) {
        try {
            JSONObject o = new JSONObject();
            o.put("in", preset.inhaleSec);
            o.put("top", preset.inhaleTopUpSec);
            o.put("hf", preset.holdFullSec);
            o.put("ex", preset.exhaleSec);
            o.put("he", preset.holdEmptySec);
            o.put("rounds", preset.defaultRounds);
            prefs.edit().putString(KEY_CUSTOM_PREFIX + techId, o.toString()).apply();
        } catch (JSONException ignored) {}
    }

    public void clearCustomTiming(String techId) {
        prefs.edit().remove(KEY_CUSTOM_PREFIX + techId).apply();
    }

    // --- Retention Streak (Discreet Energy Discipline) ---
    public long getRetentionStartMs() {
        return prefs.getLong(KEY_RETENTION_START, System.currentTimeMillis());
    }

    public long getCurrentRetentionElapsedMs() {
        return Math.max(0L, System.currentTimeMillis() - getRetentionStartMs());
    }

    public int getCurrentRetentionDays() {
        int days = (int) TimeUnit.MILLISECONDS.toDays(getCurrentRetentionElapsedMs());
        if (days > getBestRetentionDays()) {
            prefs.edit().putInt(KEY_RETENTION_BEST, days).apply();
        }
        return days;
    }

    public int getBestRetentionDays() {
        return prefs.getInt(KEY_RETENTION_BEST, 0);
    }

    public void setRetentionStartDateMs(long dateTimeMs) {
        long clean = Math.min(System.currentTimeMillis(), Math.max(0L, dateTimeMs));
        prefs.edit().putLong(KEY_RETENTION_START, clean).apply();
        getCurrentRetentionDays();
    }

    public void resetRetentionStreak(String triggerKey, String note) {
        int current = getCurrentRetentionDays();
        int best = Math.max(getBestRetentionDays(), current);
        long now = System.currentTimeMillis();
        RetentionReset reset = new RetentionReset(now, dayKeyForMs(now), current, triggerKey, note);
        List<RetentionReset> resets = getResets();
        resets.add(0, reset);
        saveResets(resets);
        prefs.edit()
                .putInt(KEY_RETENTION_BEST, best)
                .putLong(KEY_RETENTION_START, now)
                .apply();
    }

    public List<RetentionReset> getResets() {
        String raw = prefs.getString(KEY_RESETS, "[]");
        List<RetentionReset> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                out.add(RetentionReset.fromJson(arr.getJSONObject(i)));
            }
        } catch (JSONException ignored) {}
        return out;
    }

    private void saveResets(List<RetentionReset> resets) {
        JSONArray arr = new JSONArray();
        for (RetentionReset r : resets) {
            try {
                arr.put(r.toJson());
            } catch (JSONException ignored) {}
        }
        prefs.edit().putString(KEY_RESETS, arr.toString()).apply();
    }

    // --- Breathing Sessions & Stats ---
    public void addSession(SessionRecord record) {
        List<SessionRecord> list = getSessions();
        list.add(0, record);
        JSONArray arr = new JSONArray();
        int limit = Math.min(list.size(), 500);
        for (int i = 0; i < limit; i++) {
            try {
                arr.put(list.get(i).toJson());
            } catch (JSONException ignored) {}
        }
        prefs.edit().putString(KEY_SESSIONS, arr.toString()).apply();
    }

    public List<SessionRecord> getSessions() {
        String raw = prefs.getString(KEY_SESSIONS, "[]");
        List<SessionRecord> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                out.add(SessionRecord.fromJson(arr.getJSONObject(i)));
            }
        } catch (JSONException ignored) {}
        return out;
    }

    public int getBreathingStreakDays() {
        Set<String> activeDays = new HashSet<>();
        for (SessionRecord r : getSessions()) {
            activeDays.add(r.dayKey);
        }
        if (activeDays.isEmpty()) return 0;

        Calendar cal = Calendar.getInstance();
        String todayKey = dayKeyForMs(cal.getTimeInMillis());
        if (!activeDays.contains(todayKey)) {
            cal.add(Calendar.DAY_OF_YEAR, -1);
            if (!activeDays.contains(dayKeyForMs(cal.getTimeInMillis()))) {
                return 0;
            }
        }
        int streak = 0;
        while (activeDays.contains(dayKeyForMs(cal.getTimeInMillis()))) {
            streak++;
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return streak;
    }

    public int getTotalBreathMinutes() {
        long sec = 0;
        for (SessionRecord r : getSessions()) {
            sec += r.durationSec;
        }
        return (int) (sec / 60L);
    }

    public int getTodayBreathMinutes() {
        String today = dayKeyForMs(System.currentTimeMillis());
        long sec = 0;
        for (SessionRecord r : getSessions()) {
            if (today.equals(r.dayKey)) {
                sec += r.durationSec;
            }
        }
        return (int) Math.round(sec / 60.0);
    }

    public int getDistinctBreathDays() {
        Set<String> days = new HashSet<>();
        for (SessionRecord r : getSessions()) {
            days.add(r.dayKey);
        }
        return days.size();
    }

    public Map<String, DaySummary> buildMonthSummaries(int year, int monthZeroBased) {
        Map<String, Integer> sessCount = new HashMap<>();
        Map<String, Integer> sessSec = new HashMap<>();
        for (SessionRecord r : getSessions()) {
            sessCount.put(r.dayKey, sessCount.getOrDefault(r.dayKey, 0) + 1);
            sessSec.put(r.dayKey, sessSec.getOrDefault(r.dayKey, 0) + r.durationSec);
        }
        Set<String> resetDays = new HashSet<>();
        for (RetentionReset rr : getResets()) {
            resetDays.add(rr.dayKey);
        }

        long retStart = startOfDayMs(getRetentionStartMs());
        long today = startOfDayMs(System.currentTimeMillis());

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, monthZeroBased);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        Map<String, DaySummary> map = new HashMap<>();
        for (int d = 1; d <= maxDay; d++) {
            cal.set(Calendar.DAY_OF_MONTH, d);
            long dayMs = startOfDayMs(cal.getTimeInMillis());
            String key = dayKeyForMs(dayMs);
            boolean hasRetention = dayMs >= retStart && dayMs <= today && !resetDays.contains(key);
            boolean hadReset = resetDays.contains(key);
            map.put(key, new DaySummary(
                    key,
                    hasRetention,
                    hadReset,
                    sessCount.getOrDefault(key, 0),
                    sessSec.getOrDefault(key, 0)
            ));
        }
        return map;
    }

    // --- Settings ---
    public boolean isRampUpEnabled() { return prefs.getBoolean(KEY_RAMP_UP, true); }
    public void setRampUpEnabled(boolean v) { prefs.edit().putBoolean(KEY_RAMP_UP, v).apply(); }

    public CueMode getCueMode() { return CueMode.fromKey(prefs.getString(KEY_CUE_MODE, CueMode.VOICE_GUIDE.key)); }
    public void setCueMode(CueMode m) { prefs.edit().putString(KEY_CUE_MODE, m.key).apply(); }

    public AmbientMode getAmbientMode() { return AmbientMode.fromKey(prefs.getString(KEY_AMBIENT_MODE, AmbientMode.NONE.key)); }
    public void setAmbientMode(AmbientMode m) { prefs.edit().putString(KEY_AMBIENT_MODE, m.key).apply(); }

    public float getCueVolume() { return prefs.getFloat(KEY_CUE_VOL, 0.72f); }
    public void setCueVolume(float v) { prefs.edit().putFloat(KEY_CUE_VOL, clamp(v)).apply(); }

    public float getAmbientVolume() { return prefs.getFloat(KEY_AMBIENT_VOL, 0.45f); }
    public void setAmbientVolume(float v) { prefs.edit().putFloat(KEY_AMBIENT_VOL, clamp(v)).apply(); }

    public boolean isHapticsEnabled() { return prefs.getBoolean(KEY_HAPTICS, true); }
    public void setHapticsEnabled(boolean v) { prefs.edit().putBoolean(KEY_HAPTICS, v).apply(); }

    public boolean isBandhaCueEnabled() { return prefs.getBoolean(KEY_BANDHA_CUE, true); }
    public void setBandhaCueEnabled(boolean v) { prefs.edit().putBoolean(KEY_BANDHA_CUE, v).apply(); }

    public boolean isAutoNightSleep() { return prefs.getBoolean(KEY_AUTO_NIGHT, true); }
    public void setAutoNightSleep(boolean v) { prefs.edit().putBoolean(KEY_AUTO_NIGHT, v).apply(); }

    public boolean isAutoDimSleep() { return prefs.getBoolean(KEY_AUTO_DIM, true); }
    public void setAutoDimSleep(boolean v) { prefs.edit().putBoolean(KEY_AUTO_DIM, v).apply(); }

    public boolean isCheckInPromptEnabled() { return prefs.getBoolean(KEY_CHECKIN_PROMPT, true); }
    public void setCheckInPromptEnabled(boolean v) { prefs.edit().putBoolean(KEY_CHECKIN_PROMPT, v).apply(); }

    public VoiceGender getVoiceGender() { return VoiceGender.fromKey(prefs.getString(KEY_VOICE_GENDER, VoiceGender.FEMALE.key)); }
    public void setVoiceGender(VoiceGender g) { prefs.edit().putString(KEY_VOICE_GENDER, g.key).apply(); }

    public VoiceTimingMode getVoiceTimingMode() { return VoiceTimingMode.fromKey(prefs.getString(KEY_VOICE_TIMING, VoiceTimingMode.PRE_CUE.key)); }
    public void setVoiceTimingMode(VoiceTimingMode m) { prefs.edit().putString(KEY_VOICE_TIMING, m.key).apply(); }

    public boolean isPrepareEnabled() { return prefs.getBoolean(KEY_PREPARE_ENABLED, true); }
    public void setPrepareEnabled(boolean v) { prefs.edit().putBoolean(KEY_PREPARE_ENABLED, v).apply(); }

    public String getMyWhy() { return prefs.getString(KEY_MY_WHY, ""); }
    public void setMyWhy(String text) { prefs.edit().putString(KEY_MY_WHY, text == null ? "" : text.trim()).apply(); }

    // --- Urge Victories (Discreet Control Counter) ---
    public void addUrgeVictory(String triggerKey) {
        long now = System.currentTimeMillis();
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        UrgeVictory v = new UrgeVictory(now, dayKeyForMs(now), cal.get(Calendar.HOUR_OF_DAY), triggerKey);
        List<UrgeVictory> list = getUrgeVictories();
        list.add(0, v);
        JSONArray arr = new JSONArray();
        int limit = Math.min(list.size(), 500);
        for (int i = 0; i < limit; i++) {
            try { arr.put(list.get(i).toJson()); } catch (JSONException ignored) {}
        }
        prefs.edit().putString(KEY_URGE_VICTORIES, arr.toString()).apply();
    }

    public List<UrgeVictory> getUrgeVictories() {
        String raw = prefs.getString(KEY_URGE_VICTORIES, "[]");
        List<UrgeVictory> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                out.add(UrgeVictory.fromJson(arr.getJSONObject(i)));
            }
        } catch (JSONException ignored) {}
        return out;
    }

    public int getUrgeVictoryCount() {
        return getUrgeVictories().size();
    }

    public String getTopUrgeTriggerKey() {
        List<UrgeVictory> list = getUrgeVictories();
        if (list.isEmpty()) return "";
        Map<String, Integer> counts = new HashMap<>();
        String best = "";
        int bestCount = 0;
        for (UrgeVictory v : list) {
            int c = counts.getOrDefault(v.triggerKey, 0) + 1;
            counts.put(v.triggerKey, c);
            if (c > bestCount) { bestCount = c; best = v.triggerKey; }
        }
        return best;
    }

    public int getPeakUrgeHour() {
        List<UrgeVictory> list = getUrgeVictories();
        if (list.isEmpty()) return -1;
        int[] bins = new int[24];
        int bestHour = 0;
        int bestCount = 0;
        for (UrgeVictory v : list) {
            int h = Math.max(0, Math.min(23, v.hourOfDay));
            bins[h]++;
            if (bins[h] > bestCount) { bestCount = bins[h]; bestHour = h; }
        }
        return bestHour;
    }

    public String getLanguageMode() { return prefs.getString(KEY_LANG, "system"); }
    public void setLanguageMode(String lang) { prefs.edit().putString(KEY_LANG, lang).apply(); }

    // --- Privacy Lock (Discreet PIN + Optional Biometric) ---
    public boolean isPinEnabled() {
        return !prefs.getString(KEY_PIN_HASH, "").isEmpty();
    }

    public void setPin(String pin) {
        if (pin == null || pin.isEmpty()) {
            prefs.edit().remove(KEY_PIN_HASH).putBoolean(KEY_LOCK_BIOMETRIC, false).apply();
        } else {
            prefs.edit().putString(KEY_PIN_HASH, hashPin(pin)).apply();
        }
    }

    public boolean verifyPin(String pin) {
        String saved = prefs.getString(KEY_PIN_HASH, "");
        return !saved.isEmpty() && saved.equals(hashPin(pin));
    }

    public boolean isBiometricEnabled() {
        return isPinEnabled() && prefs.getBoolean(KEY_LOCK_BIOMETRIC, false);
    }

    public void setBiometricEnabled(boolean v) {
        prefs.edit().putBoolean(KEY_LOCK_BIOMETRIC, v).apply();
    }

    private String hashPin(String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(("prananox:" + pin).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format(Locale.US, "%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return pin;
        }
    }

    public void clearAllHistory() {
        prefs.edit()
                .remove(KEY_SESSIONS)
                .remove(KEY_RESETS)
                .remove(KEY_URGE_VICTORIES)
                .putInt(KEY_RETENTION_BEST, 0)
                .putLong(KEY_RETENTION_START, System.currentTimeMillis())
                .apply();
    }

    private float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
