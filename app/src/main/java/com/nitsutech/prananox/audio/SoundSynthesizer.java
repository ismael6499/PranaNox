package com.nitsutech.prananox.audio;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;

import com.nitsutech.prananox.model.AmbientMode;
import com.nitsutech.prananox.model.BreathPhase;
import com.nitsutech.prananox.model.CueMode;

import java.util.Random;

/**
 * Real-time stereo PCM synthesizer written in pure Java.
 * Produces warm harmonic breathing cues, Tibetan singing bowl transitions,
 * soft minimalist beeps, progressive Alpha->Theta->Delta binaural beats,
 * brown noise, and organic soft rain with zero external audio assets.
 */
public class SoundSynthesizer {
    private static final int SAMPLE_RATE = 44100;
    private static final int FRAMES_PER_BUFFER = 1024;
    private static final double TWO_PI = Math.PI * 2.0;

    private Thread audioThread;
    private volatile boolean running = false;
    private volatile boolean paused = false;

    private volatile CueMode cueMode = CueMode.HARMONIC;
    private volatile AmbientMode ambientMode = AmbientMode.NONE;
    private volatile float cueVolume = 0.72f;
    private volatile float ambientVolume = 0.45f;
    private volatile float targetMasterGain = 1.0f;

    // Harmonic breath state updated from session engine
    private volatile BreathPhase currentPhase = BreathPhase.REST;
    private volatile float phaseProgress = 0f;
    private volatile float sessionProgress = 0f;

    // Triggered one-shot events (bowl / beep / countdown)
    private volatile boolean bowlPending = false;
    private volatile float bowlFreq = 261.63f;
    private volatile boolean beepPending = false;
    private volatile float beepFreq = 440f;
    private volatile float beepDurationSec = 0.08f;
    private volatile float beepAmp = 0.35f;

    // Audio synthesis state (only touched on audio thread)
    private double harmonicPhase = 0.0;
    private double harmonicFifthPhase = 0.0;
    private double harmonicFreqCur = 220.0;
    private double harmonicAmpCur = 0.0;

    private double binPhaseL = 0.0;
    private double binPhaseR = 0.0;
    private double brownL = 0.0;
    private double brownR = 0.0;
    private double rainLpL = 0.0;
    private double rainLpR = 0.0;
    private double dropEnvL = 0.0;
    private double dropEnvR = 0.0;
    private double dropPhaseL = 0.0;
    private double dropPhaseR = 0.0;
    private double dropFreqL = 1200.0;
    private double dropFreqR = 1400.0;

    private double bowlT = -1.0;
    private double bowlBaseFreq = 261.63;
    private double bowlPhase1 = 0.0;
    private double bowlPhase2 = 0.0;
    private double bowlPhase3 = 0.0;

    private double beepT = -1.0;
    private double beepCurFreq = 440.0;
    private double beepCurDur = 0.08;
    private double beepCurAmp = 0.35;
    private double beepPhase = 0.0;

    private double masterGainCur = 0.0;
    private final Random random = new Random();

    public void setConfig(CueMode cueMode, AmbientMode ambientMode, float cueVol, float ambVol) {
        this.cueMode = cueMode;
        this.ambientMode = ambientMode;
        this.cueVolume = Math.max(0f, Math.min(1f, cueVol));
        this.ambientVolume = Math.max(0f, Math.min(1f, ambVol));
    }

    public void updateBreathState(BreathPhase phase, float phaseProg, float sessionProg) {
        this.currentPhase = phase;
        this.phaseProgress = Math.max(0f, Math.min(1f, phaseProg));
        this.sessionProgress = Math.max(0f, Math.min(1f, sessionProg));
    }

    public void triggerPhaseCue(BreathPhase phase) {
        CueMode mode = this.cueMode;
        if (mode == CueMode.BOWL) {
            switch (phase) {
                case INHALE: bowlFreq = 261.63f; break;         // C4
                case INHALE_TOP_UP: bowlFreq = 329.63f; break;  // E4
                case HOLD_FULL: bowlFreq = 392.00f; break;      // G4
                case EXHALE: bowlFreq = 220.00f; break;         // A3
                case HOLD_EMPTY: bowlFreq = 174.61f; break;     // F3
                default: bowlFreq = 246.94f; break;
            }
            bowlPending = true;
        } else if (mode == CueMode.HARMONIC || mode == CueMode.VOICE_GUIDE) {
            // Subtle crisp phase-transition ping so eyes-closed users hear every exact boundary
            switch (phase) {
                case INHALE: beepFreq = 392.00f; beepDurationSec = 0.09f; beepAmp = mode == CueMode.VOICE_GUIDE ? 0.14f : 0.24f; break;
                case INHALE_TOP_UP: beepFreq = 523.25f; beepDurationSec = 0.07f; beepAmp = mode == CueMode.VOICE_GUIDE ? 0.14f : 0.24f; break;
                case HOLD_FULL: beepFreq = 587.33f; beepDurationSec = 0.11f; beepAmp = mode == CueMode.VOICE_GUIDE ? 0.16f : 0.28f; break;
                case EXHALE: beepFreq = 329.63f; beepDurationSec = 0.12f; beepAmp = mode == CueMode.VOICE_GUIDE ? 0.13f : 0.24f; break;
                case HOLD_EMPTY: beepFreq = 246.94f; beepDurationSec = 0.10f; beepAmp = mode == CueMode.VOICE_GUIDE ? 0.11f : 0.20f; break;
                default: beepFreq = 349.23f; beepDurationSec = 0.08f; beepAmp = 0.16f; break;
            }
            beepPending = true;
        } else if (mode == CueMode.BEEPS) {
            switch (phase) {
                case INHALE: beepFreq = 523.25f; beepDurationSec = 0.11f; beepAmp = 0.36f; break;
                case INHALE_TOP_UP: beepFreq = 659.25f; beepDurationSec = 0.09f; beepAmp = 0.34f; break;
                case HOLD_FULL: beepFreq = 587.33f; beepDurationSec = 0.14f; beepAmp = 0.30f; break;
                case EXHALE: beepFreq = 392.00f; beepDurationSec = 0.14f; beepAmp = 0.34f; break;
                case HOLD_EMPTY: beepFreq = 329.63f; beepDurationSec = 0.12f; beepAmp = 0.25f; break;
                default: beepFreq = 440.00f; beepDurationSec = 0.08f; beepAmp = 0.22f; break;
            }
            beepPending = true;
        }
    }

    public void triggerCountdownTick() {
        if (cueMode == CueMode.BEEPS) {
            beepFreq = 440f;
            beepDurationSec = 0.045f;
            beepAmp = 0.18f;
            beepPending = true;
        }
    }

    public void triggerSessionCompleteBell() {
        bowlFreq = 293.66f; // warm D4
        bowlPending = true;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
        this.targetMasterGain = paused ? 0.0f : 1.0f;
    }

    public void beginFadeOut() {
        this.targetMasterGain = 0.0f;
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        paused = false;
        targetMasterGain = 1.0f;
        masterGainCur = 0.0;
        audioThread = new Thread(this::renderLoop, "PranaNoxAudio");
        audioThread.setDaemon(true);
        audioThread.start();
    }

    public synchronized void stop() {
        running = false;
        Thread t = audioThread;
        audioThread = null;
        if (t != null) {
            try {
                t.join(400);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public boolean isRunning() {
        return running;
    }

    private void renderLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);

        int minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
        );
        int bufSizeBytes = Math.max(minBuf, FRAMES_PER_BUFFER * 4 * 2);

        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build())
                .setBufferSizeInBytes(bufSizeBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build();

        short[] pcm = new short[FRAMES_PER_BUFFER * 2];
        track.play();

        final double dt = 1.0 / SAMPLE_RATE;

        try {
            while (running) {
                if (bowlPending) {
                    bowlPending = false;
                    bowlBaseFreq = bowlFreq;
                    bowlT = 0.0;
                    bowlPhase1 = 0.0;
                    bowlPhase2 = 0.0;
                    bowlPhase3 = 0.0;
                }
                if (beepPending) {
                    beepPending = false;
                    beepCurFreq = beepFreq;
                    beepCurDur = beepDurationSec;
                    beepCurAmp = beepAmp;
                    beepT = 0.0;
                    beepPhase = 0.0;
                }

                CueMode cMode = this.cueMode;
                AmbientMode aMode = this.ambientMode;
                float cVol = this.cueVolume;
                float aVol = this.ambientVolume;
                BreathPhase phase = this.currentPhase;
                float pProg = this.phaseProgress;
                float sProg = this.sessionProgress;
                float mTarget = this.targetMasterGain;

                double targetHarmFreq = harmonicTargetFreq(phase, pProg);
                double targetHarmAmp = (cMode == CueMode.HARMONIC)
                        ? harmonicTargetAmp(phase, pProg)
                        : (cMode == CueMode.VOICE_GUIDE ? harmonicTargetAmp(phase, pProg) * 0.42 : 0.0);

                for (int i = 0; i < FRAMES_PER_BUFFER; i++) {
                    masterGainCur += (mTarget - masterGainCur) * 0.0018;

                    double left = 0.0;
                    double right = 0.0;

                    // 1. Harmonic breathing drone
                    harmonicFreqCur += (targetHarmFreq - harmonicFreqCur) * 0.0007;
                    harmonicAmpCur += (targetHarmAmp - harmonicAmpCur) * 0.0009;
                    if (harmonicAmpCur > 0.0004) {
                        harmonicPhase += TWO_PI * harmonicFreqCur * dt;
                        harmonicFifthPhase += TWO_PI * (harmonicFreqCur * 1.4983) * dt;
                        if (harmonicPhase > TWO_PI) harmonicPhase -= TWO_PI;
                        if (harmonicFifthPhase > TWO_PI) harmonicFifthPhase -= TWO_PI;
                        double h = (Math.sin(harmonicPhase) * 0.78 + Math.sin(harmonicFifthPhase) * 0.16)
                                * harmonicAmpCur * cVol * 0.34;
                        left += h;
                        right += h;
                    }

                    // 2. Singing bowl one-shot transition
                    if (bowlT >= 0.0) {
                        double env = Math.exp(-bowlT * 1.15) * Math.min(1.0, bowlT / 0.015);
                        bowlPhase1 += TWO_PI * bowlBaseFreq * dt;
                        bowlPhase2 += TWO_PI * (bowlBaseFreq * 2.756) * dt;
                        bowlPhase3 += TWO_PI * (bowlBaseFreq * 5.404) * dt;
                        double wobble = 0.92 + 0.08 * Math.sin(TWO_PI * 2.2 * bowlT);
                        double bowl = (Math.sin(bowlPhase1) * 0.70
                                + Math.sin(bowlPhase2) * 0.22 * Math.exp(-bowlT * 0.9)
                                + Math.sin(bowlPhase3) * 0.08 * Math.exp(-bowlT * 1.8))
                                * env * wobble * cVol * 0.42;
                        left += bowl;
                        right += bowl;
                        bowlT += dt;
                        if (bowlT > 4.2) bowlT = -1.0;
                    }

                    // 3. Soft minimalist beep
                    if (beepT >= 0.0) {
                        double env = Math.sin(Math.PI * Math.min(1.0, beepT / beepCurDur));
                        beepPhase += TWO_PI * beepCurFreq * dt;
                        double beep = Math.sin(beepPhase) * env * beepCurAmp * cVol;
                        left += beep;
                        right += beep;
                        beepT += dt;
                        if (beepT >= beepCurDur) beepT = -1.0;
                    }

                    // 4. Ambient / Sleep layer
                    if (aMode != AmbientMode.NONE && aVol > 0.001f) {
                        if (aMode == AmbientMode.BROWN_NOISE) {
                            double wL = random.nextDouble() * 2.0 - 1.0;
                            double wR = random.nextDouble() * 2.0 - 1.0;
                            brownL = (brownL + 0.02 * wL) / 1.02;
                            brownR = (brownR + 0.02 * wR) / 1.02;
                            double scale = aVol * 1.9;
                            left += Math.tanh(brownL * scale) * 0.36;
                            right += Math.tanh(brownR * scale) * 0.36;
                        } else if (aMode == AmbientMode.RAIN) {
                            double wL = random.nextDouble() * 2.0 - 1.0;
                            double wR = random.nextDouble() * 2.0 - 1.0;
                            rainLpL += 0.14 * (wL - rainLpL);
                            rainLpR += 0.14 * (wR - rainLpR);
                            if (dropEnvL < 0.002 && random.nextDouble() < 0.00018) {
                                dropEnvL = 0.06 + random.nextDouble() * 0.09;
                                dropFreqL = 900.0 + random.nextDouble() * 1100.0;
                                dropPhaseL = 0.0;
                            }
                            if (dropEnvR < 0.002 && random.nextDouble() < 0.00018) {
                                dropEnvR = 0.06 + random.nextDouble() * 0.09;
                                dropFreqR = 900.0 + random.nextDouble() * 1100.0;
                                dropPhaseR = 0.0;
                            }
                            dropEnvL *= 0.9965;
                            dropEnvR *= 0.9965;
                            dropPhaseL += TWO_PI * dropFreqL * dt;
                            dropPhaseR += TWO_PI * dropFreqR * dt;
                            double rL = rainLpL * 0.34 + Math.sin(dropPhaseL) * dropEnvL * 0.35;
                            double rR = rainLpR * 0.34 + Math.sin(dropPhaseR) * dropEnvR * 0.35;
                            left += rL * aVol * 0.72;
                            right += rR * aVol * 0.72;
                        } else {
                            // Binaural Beats (stereo required)
                            double carrier = 180.0;
                            double beatHz = 8.0;
                            if (aMode == AmbientMode.BINAURAL_ALPHA) {
                                carrier = 216.0;
                                beatHz = 10.0;
                            } else if (aMode == AmbientMode.BINAURAL_THETA) {
                                carrier = 176.0;
                                beatHz = 5.0;
                            } else if (aMode == AmbientMode.BINAURAL_DELTA) {
                                carrier = 148.0;
                                beatHz = 2.0;
                            } else if (aMode == AmbientMode.BINAURAL_PROGRESSIVE) {
                                carrier = 192.0 - 40.0 * sProg;
                                if (sProg < 0.5f) {
                                    beatHz = 10.0 - (sProg / 0.5f) * 5.0; // Alpha -> Theta
                                } else {
                                    beatHz = 5.0 - ((sProg - 0.5f) / 0.5f) * 3.0; // Theta -> Delta
                                }
                            }
                            double fL = carrier - beatHz * 0.5;
                            double fR = carrier + beatHz * 0.5;
                            binPhaseL += TWO_PI * fL * dt;
                            binPhaseR += TWO_PI * fR * dt;
                            if (binPhaseL > TWO_PI) binPhaseL -= TWO_PI;
                            if (binPhaseR > TWO_PI) binPhaseR -= TWO_PI;
                            // Soft low warm carrier blended with faint comforting brown undertone
                            double wL = random.nextDouble() * 2.0 - 1.0;
                            double wR = random.nextDouble() * 2.0 - 1.0;
                            brownL = (brownL + 0.015 * wL) / 1.015;
                            brownR = (brownR + 0.015 * wR) / 1.015;
                            double amp = aVol * 0.24;
                            left += Math.sin(binPhaseL) * amp + brownL * aVol * 0.14;
                            right += Math.sin(binPhaseR) * amp + brownR * aVol * 0.14;
                        }
                    }

                    left *= masterGainCur;
                    right *= masterGainCur;

                    // Soft clip safety
                    left = Math.max(-0.98, Math.min(0.98, left));
                    right = Math.max(-0.98, Math.min(0.98, right));

                    pcm[i * 2] = (short) (left * 32767.0);
                    pcm[i * 2 + 1] = (short) (right * 32767.0);
                }

                if (!paused || masterGainCur > 0.002) {
                    track.write(pcm, 0, pcm.length);
                } else {
                    try {
                        Thread.sleep(25);
                    } catch (InterruptedException ignored) {
                        break;
                    }
                }
            }
        } finally {
            try {
                track.pause();
                track.flush();
                track.stop();
            } catch (Exception ignored) {}
            track.release();
        }
    }

    private double harmonicTargetFreq(BreathPhase phase, float p) {
        double eased = 0.5 - 0.5 * Math.cos(Math.PI * p);
        switch (phase) {
            case INHALE:
                return 196.0 + (293.66 - 196.0) * eased; // G3 -> D4
            case INHALE_TOP_UP:
                return 293.66 + (329.63 - 293.66) * eased; // D4 -> E4
            case HOLD_FULL:
                return 293.66;
            case EXHALE:
                return 293.66 - (293.66 - 164.81) * eased; // D4 -> E3
            case HOLD_EMPTY:
                return 146.83; // D3 soft low hum
            default:
                return 196.0;
        }
    }

    private double harmonicTargetAmp(BreathPhase phase, float p) {
        switch (phase) {
            case INHALE:
                return 0.45 + 0.45 * p;
            case INHALE_TOP_UP:
                return 0.90;
            case HOLD_FULL:
                return 0.58 + 0.08 * Math.sin(Math.PI * p);
            case EXHALE:
                return 0.80 - 0.52 * p;
            case HOLD_EMPTY:
                return 0.22;
            default:
                return 0.0;
        }
    }
}
