package com.nitsutech.prananox.audio;

import android.content.Context;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/**
 * Lightweight offline voice cue helper backed by Android's built-in TextToSpeech.
 * Gently announces phase changes (Inhale / Hold / Exhale / nostril side) for eyes-closed practice.
 */
public class VoiceGuide {
    private TextToSpeech tts;
    private volatile boolean ready = false;
    private volatile boolean enabled = true;
    private volatile float volume = 0.72f;
    private String pendingText = null;

    public VoiceGuide(Context context) {
        try {
            Context appCtx = context.getApplicationContext();
            Locale locale = appCtx.getResources().getConfiguration().getLocales().get(0);
            tts = new TextToSpeech(appCtx, status -> {
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    int langRes = tts.setLanguage(locale != null ? locale : Locale.getDefault());
                    if (langRes == TextToSpeech.LANG_MISSING_DATA
                            || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(Locale.US);
                    }
                    tts.setSpeechRate(0.90f);
                    tts.setPitch(0.95f);
                    ready = true;
                    String queued = pendingText;
                    pendingText = null;
                    if (queued != null && enabled) {
                        speakInternal(queued);
                    }
                }
            });
        } catch (Exception ignored) {
            ready = false;
        }
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            stopSpeaking();
        }
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0f, Math.min(1f, volume));
    }

    public void speak(String text) {
        if (!enabled || text == null || text.isEmpty()) return;
        if (!ready) {
            pendingText = text;
            return;
        }
        speakInternal(text);
    }

    private void speakInternal(String text) {
        if (tts == null || !ready) return;
        try {
            Bundle params = new Bundle();
            params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume);
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "pn_cue_" + System.nanoTime());
        } catch (Exception ignored) {}
    }

    public void stopSpeaking() {
        try {
            if (tts != null) tts.stop();
        } catch (Exception ignored) {}
    }

    public void shutdown() {
        ready = false;
        pendingText = null;
        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
                tts = null;
            }
        } catch (Exception ignored) {}
    }
}
