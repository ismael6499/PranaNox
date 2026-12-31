package com.nitsutech.prananox.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;

import com.nitsutech.prananox.model.VoiceGender;

import java.util.Locale;

/**
 * Plays studio-quality bundled offline neural voice clips (female/male, EN/ES),
 * falling back seamlessly to Android TextToSpeech if a clip resource is unavailable.
 */
public class VoiceGuide {
    private final Context appCtx;
    private MediaPlayer player;
    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private volatile boolean enabled = true;
    private volatile float volume = 0.78f;
    private volatile VoiceGender gender = VoiceGender.FEMALE;

    public VoiceGuide(Context context) {
        this.appCtx = context.getApplicationContext();
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) stopSpeaking();
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0f, Math.min(1f, volume));
        MediaPlayer mp = player;
        if (mp != null) {
            try { mp.setVolume(this.volume, this.volume); } catch (Exception ignored) {}
        }
    }

    public void setGender(VoiceGender gender) {
        this.gender = gender == null ? VoiceGender.FEMALE : gender;
    }

    public void speakClip(String clipKey, String fallbackText) {
        if (!enabled || clipKey == null || clipKey.isEmpty()) return;
        String lang = resolveLangCode();
        String resName = "v_" + lang + "_" + gender.key + "_" + clipKey;
        int resId = appCtx.getResources().getIdentifier(resName, "raw", appCtx.getPackageName());
        if (resId == 0) {
            // Try English fallback clip before TTS
            resId = appCtx.getResources().getIdentifier("v_en_" + gender.key + "_" + clipKey, "raw", appCtx.getPackageName());
        }
        if (resId != 0) {
            playRaw(resId);
        } else if (fallbackText != null && !fallbackText.isEmpty()) {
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

    private synchronized void playRaw(int resId) {
        stopMediaPlayer();
        try {
            MediaPlayer mp = MediaPlayer.create(appCtx, resId);
            if (mp == null) return;
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            mp.setVolume(volume, volume);
            mp.setOnCompletionListener(completed -> {
                synchronized (VoiceGuide.this) {
                    if (player == completed) {
                        player = null;
                    }
                }
                try { completed.release(); } catch (Exception ignored) {}
            });
            mp.setOnErrorListener((m, what, extra) -> {
                synchronized (VoiceGuide.this) {
                    if (player == m) player = null;
                }
                try { m.release(); } catch (Exception ignored) {}
                return true;
            });
            player = mp;
            mp.start();
        } catch (Exception ignored) {}
    }

    private synchronized void stopMediaPlayer() {
        if (player != null) {
            try {
                if (player.isPlaying()) player.stop();
            } catch (Exception ignored) {}
            try {
                player.release();
            } catch (Exception ignored) {}
            player = null;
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
        stopMediaPlayer();
        try {
            if (tts != null) tts.stop();
        } catch (Exception ignored) {}
    }

    public void shutdown() {
        stopMediaPlayer();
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
