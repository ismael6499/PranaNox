package com.nitsutech.prananox.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.util.Log;

import com.nitsutech.prananox.model.VoiceGender;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Low-latency offline neural voice player using SoundPool (preloaded per language/gender pack)
 * with exact ffprobe durations from VoiceClipMeta to guarantee zero overlapping or cut-off cues.
 */
public class VoiceGuide {
    private static final String TAG = "PranaSync";
    private static final String[] ALL_KEYS = new String[]{
            "prepare", "inhale", "top_up", "hold", "hold_bandha", "exhale", "hold_empty",
            "inhale_left_long", "inhale_right_long", "exhale_left_long", "exhale_right_long",
            "hold_both_long", "left_short", "right_short", "exhale_left_short", "exhale_right_short",
            "complete"
    };

    private final Context appCtx;
    private SoundPool soundPool;
    private final Map<String, Integer> loadedIds = new HashMap<>();
    private final Map<Integer, Boolean> readyStreams = new HashMap<>();
    private String loadedPack = "";
    private int activeStreamId = 0;
    private String pendingClipKey = null;
    private String pendingFallbackText = null;
    private int pendingSampleId = 0;

    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private volatile boolean enabled = true;
    private volatile float volume = 0.80f;
    private volatile VoiceGender gender = VoiceGender.FEMALE;
    private volatile long busyUntilElapsedMs = 0L;

    public VoiceGuide(Context context) {
        this.appCtx = context.getApplicationContext();
        initSoundPool();
        preloadPack(resolveLangCode(), gender);
    }

    private void initSoundPool() {
        soundPool = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build())
                .build();
        soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
            if (status == 0) {
                readyStreams.put(sampleId, true);
                synchronized (VoiceGuide.this) {
                    if (pendingSampleId == sampleId && pendingClipKey != null && enabled) {
                        String keyToPlay = pendingClipKey;
                        pendingClipKey = null;
                        pendingFallbackText = null;
                        pendingSampleId = 0;
                        int durMs = getClipDurationMs(keyToPlay);
                        activeStreamId = pool.play(sampleId, volume, volume, 1, 0, 1.0f);
                        busyUntilElapsedMs = SystemClock.elapsedRealtime() + durMs;
                        Log.d(TAG, "PLAY_READY clip=" + keyToPlay + " durMs=" + durMs + " stream=" + activeStreamId);
                    }
                }
            }
        });
    }

    private synchronized void preloadPack(String lang, VoiceGender g) {
        String pack = lang + "_" + g.key;
        if (pack.equals(loadedPack)) return;
        for (Integer sid : loadedIds.values()) {
            try { soundPool.unload(sid); } catch (Exception ignored) {}
        }
        loadedIds.clear();
        readyStreams.clear();
        loadedPack = pack;

        for (String key : ALL_KEYS) {
            String resName = resolveResName(key, lang, g);
            int resId = appCtx.getResources().getIdentifier(resName, "raw", appCtx.getPackageName());
            if (resId != 0) {
                int sampleId = soundPool.load(appCtx, resId, 1);
                loadedIds.put(key, sampleId);
            }
        }
        Log.d(TAG, "preloaded pack=" + pack + " clips=" + loadedIds.size());
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) stopSpeaking();
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0f, Math.min(1f, volume));
        if (soundPool != null && activeStreamId != 0) {
            try { soundPool.setVolume(activeStreamId, this.volume, this.volume); } catch (Exception ignored) {}
        }
    }

    public void setGender(VoiceGender gender) {
        VoiceGender next = gender == null ? VoiceGender.FEMALE : gender;
        if (this.gender != next) {
            this.gender = next;
            preloadPack(resolveLangCode(), next);
        }
    }

    public int getClipDurationMs(String clipKey) {
        if (clipKey == null || clipKey.isEmpty()) return 0;
        String resName = resolveResName(clipKey, resolveLangCode(), gender);
        return VoiceClipMeta.durationMs(resName, 1200);
    }

    public boolean isBusy() {
        return SystemClock.elapsedRealtime() < busyUntilElapsedMs;
    }

    public void speakClip(String clipKey, String fallbackText) {
        if (!enabled || clipKey == null || clipKey.isEmpty()) return;
        String lang = resolveLangCode();
        preloadPack(lang, gender);

        long now = SystemClock.elapsedRealtime();
        int durMs = getClipDurationMs(clipKey);
        if (now < busyUntilElapsedMs) {
            Log.w(TAG, "OVERLAP_PREVENTED clip=" + clipKey + " remainingBusyMs=" + (busyUntilElapsedMs - now));
            stopActiveStream();
        }

        Integer sid = loadedIds.get(clipKey);
        if (sid != null && soundPool != null) {
            if (Boolean.TRUE.equals(readyStreams.get(sid))) {
                synchronized (this) {
                    pendingClipKey = null;
                    pendingFallbackText = null;
                    pendingSampleId = 0;
                }
                activeStreamId = soundPool.play(sid, volume, volume, 1, 0, 1.0f);
                busyUntilElapsedMs = now + durMs;
                Log.d(TAG, "PLAY clip=" + resolveResName(clipKey, lang, gender) + " durMs=" + durMs + " stream=" + activeStreamId);
            } else {
                // Still decoding asynchronously (~100ms): queue for instant playback, NEVER fall back to robotic TTS!
                synchronized (this) {
                    pendingClipKey = clipKey;
                    pendingFallbackText = fallbackText;
                    pendingSampleId = sid;
                    busyUntilElapsedMs = now + durMs + 150;
                }
                Log.d(TAG, "QUEUED_WAITING_LOAD clip=" + resolveResName(clipKey, lang, gender) + " durMs=" + durMs);
            }
            return;
        }
        if (fallbackText != null && !fallbackText.isEmpty()) {
            busyUntilElapsedMs = now + durMs;
            Log.d(TAG, "PLAY_TTS_FALLBACK clip=" + clipKey + " durMs=" + durMs);
            speakTtsFallback(fallbackText);
        }
    }

    private String resolveLangCode() {
        Locale loc = appCtx.getResources().getConfiguration().getLocales().get(0);
        if (loc != null && "es".equalsIgnoreCase(loc.getLanguage())) {
            return "es";
        }
        return "en";
    }

    private String resolveResName(String clipKey, String lang, VoiceGender g) {
        String candidate = "v_" + lang + "_" + g.key + "_" + clipKey;
        int resId = appCtx.getResources().getIdentifier(candidate, "raw", appCtx.getPackageName());
        if (resId != 0) return candidate;
        return "v_en_" + g.key + "_" + clipKey;
    }

    private void stopActiveStream() {
        if (soundPool != null && activeStreamId != 0) {
            try { soundPool.stop(activeStreamId); } catch (Exception ignored) {}
            activeStreamId = 0;
        }
    }

    private void speakTtsFallback(String text) {
        if (tts == null) {
            Locale locale = appCtx.getResources().getConfiguration().getLocales().get(0);
            try {
                tts = new TextToSpeech(appCtx, status -> {
                    if (status == TextToSpeech.SUCCESS && tts != null) {
                        tts.setLanguage(locale != null ? locale : Locale.US);
                        tts.setSpeechRate(0.90f);
                        ttsReady = true;
                        speakTtsNow(text);
                    }
                });
            } catch (Exception ignored) {}
            return;
        }
        if (ttsReady) speakTtsNow(text);
    }

    private void speakTtsNow(String text) {
        try {
            Bundle params = new Bundle();
            params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume);
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "pn_fb_" + System.nanoTime());
        } catch (Exception ignored) {}
    }

    public void stopSpeaking() {
        synchronized (this) {
            pendingClipKey = null;
            pendingFallbackText = null;
            pendingSampleId = 0;
        }
        stopActiveStream();
        busyUntilElapsedMs = 0L;
        try {
            if (tts != null) tts.stop();
        } catch (Exception ignored) {}
    }

    public void shutdown() {
        stopSpeaking();
        loadedIds.clear();
        readyStreams.clear();
        if (soundPool != null) {
            try { soundPool.release(); } catch (Exception ignored) {}
            soundPool = null;
        }
        ttsReady = false;
        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
                tts = null;
            }
        } catch (Exception ignored) {}
    }
}
