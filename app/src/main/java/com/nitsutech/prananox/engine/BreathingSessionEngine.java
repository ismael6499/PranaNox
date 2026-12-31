package com.nitsutech.prananox.engine;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.model.BreathPhase;
import com.nitsutech.prananox.model.BreathTechnique;
import com.nitsutech.prananox.model.BreathTechnique.TimingPreset;
import com.nitsutech.prananox.model.FlowSequence;
import com.nitsutech.prananox.model.VoiceTimingMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java breathing session engine with monotonic timing, supporting:
 * - Optional 3-second preparation countdown (PREPARE)
 * - Voice timing modes: PRE_CUE (~1.15s before next phase), PAUSE_GAP (1.0s calm gap), IMMEDIATE
 * - Adaptive round awareness (detailed instructions rounds 1-2, calm short cues rounds 3+)
 * - Double inhale (Physiological Sigh), auto ramp-up, progressive sleep slowdown
 * - Nadi Shodhana L/R alternating nostril tracking & Mula Bandha upward focus cue
 */
public class BreathingSessionEngine {
    public enum NostrilSide { NONE, LEFT, RIGHT }

    private static final float PREPARE_DURATION_SEC = 3.2f;
    private static final float PRE_CUE_LEAD_SEC = 1.15f;
    private static final float PAUSE_GAP_SEC = 0.95f;

    public static class Snapshot {
        public final BreathTechnique technique;
        public final int stepIndex;
        public final int totalSteps;
        public final BreathPhase phase;
        public final BreathPhase upcomingPhase;
        public final float phaseProgress;
        public final float phaseRemainingSec;
        public final float phaseDurationSec;
        public final float orbScale;
        public final int round;
        public final int totalRounds;
        public final int elapsedTotalSec;
        public final int estimatedTotalSec;
        public final float sessionProgress;
        public final NostrilSide nostril;
        public final boolean bandhaCueActive;
        public final boolean rampUpActive;
        public final boolean paused;
        public final boolean finished;
        public final int wholeSecondChanged;

        public Snapshot(BreathTechnique technique, int stepIndex, int totalSteps,
                        BreathPhase phase, BreathPhase upcomingPhase,
                        float phaseProgress, float phaseRemainingSec,
                        float phaseDurationSec, float orbScale, int round, int totalRounds,
                        int elapsedTotalSec, int estimatedTotalSec, float sessionProgress,
                        NostrilSide nostril, boolean bandhaCueActive, boolean rampUpActive,
                        boolean paused, boolean finished, int wholeSecondChanged) {
            this.technique = technique;
            this.stepIndex = stepIndex;
            this.totalSteps = totalSteps;
            this.phase = phase;
            this.upcomingPhase = upcomingPhase;
            this.phaseProgress = phaseProgress;
            this.phaseRemainingSec = phaseRemainingSec;
            this.phaseDurationSec = phaseDurationSec;
            this.orbScale = orbScale;
            this.round = round;
            this.totalRounds = totalRounds;
            this.elapsedTotalSec = elapsedTotalSec;
            this.estimatedTotalSec = estimatedTotalSec;
            this.sessionProgress = sessionProgress;
            this.nostril = nostril;
            this.bandhaCueActive = bandhaCueActive;
            this.rampUpActive = rampUpActive;
            this.paused = paused;
            this.finished = finished;
            this.wholeSecondChanged = wholeSecondChanged;
        }
    }

    public interface Listener {
        void onTick(Snapshot snapshot);
        void onPrepareStarted();
        void onPhaseChanged(BreathPhase newPhase, NostrilSide nostril, boolean bandhaActive, int roundInStep);
        void onPreCue(BreathPhase upcomingPhase, NostrilSide upcomingNostril, boolean upcomingBandha, int upcomingRound);
        void onCompleted(int elapsedSec, int roundsCompleted);
    }

    private static class CompiledStep {
        final BreathTechnique tech;
        final TimingPreset preset;
        final int targetDurationSec;

        CompiledStep(BreathTechnique tech, TimingPreset preset, int targetDurationSec) {
            this.tech = tech;
            this.preset = preset;
            this.targetDurationSec = targetDurationSec;
        }
    }

    private static class NextInfo {
        final BreathPhase phase;
        final NostrilSide nostril;
        final int round;
        final boolean finishesAll;

        NextInfo(BreathPhase phase, NostrilSide nostril, int round, boolean finishesAll) {
            this.phase = phase;
            this.nostril = nostril;
            this.round = round;
            this.finishesAll = finishesAll;
        }
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Listener listener;
    private final List<CompiledStep> steps = new ArrayList<>();
    private final boolean rampUpEnabled;
    private final boolean bandhaCueEnabled;
    private final boolean prepareEnabled;
    private volatile VoiceTimingMode voiceTimingMode;

    private boolean running = false;
    private boolean paused = false;
    private int stepIdx = 0;
    private int roundInStep = 1;
    private int totalRoundsCompleted = 0;
    private BreathPhase currentPhase = BreathPhase.INHALE;
    private BreathPhase pendingAfterGap = null;
    private NostrilSide pendingNostrilAfterGap = NostrilSide.NONE;
    private float currentPhaseDurSec = 4f;
    private float currentPhaseElapsedSec = 0f;
    private float stepElapsedSec = 0f;
    private float totalElapsedSec = 0f;
    private int estimatedTotalSec = 60;
    private int lastWholeSecLeft = -1;
    private long lastTickMs = 0L;
    private NostrilSide nostrilSide = NostrilSide.NONE;
    private boolean preCueFiredThisPhase = false;
    private float lastOrbScale = 0.25f;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!running || paused) return;
            long now = SystemClock.elapsedRealtime();
            float dt = Math.min(0.25f, Math.max(0f, (now - lastTickMs) / 1000f));
            lastTickMs = now;
            advance(dt);
            if (running && !paused) {
                handler.postDelayed(this, 33L);
            }
        }
    };

    public BreathingSessionEngine(Listener listener, boolean rampUpEnabled, boolean bandhaCueEnabled,
                                  boolean prepareEnabled, VoiceTimingMode voiceTimingMode) {
        this.listener = listener;
        this.rampUpEnabled = rampUpEnabled;
        this.bandhaCueEnabled = bandhaCueEnabled;
        this.prepareEnabled = prepareEnabled;
        this.voiceTimingMode = voiceTimingMode == null ? VoiceTimingMode.PRE_CUE : voiceTimingMode;
    }

    public void setVoiceTimingMode(VoiceTimingMode mode) {
        if (mode != null) this.voiceTimingMode = mode;
    }

    public void loadSingle(BreathTechnique tech, TimingPreset preset) {
        steps.clear();
        steps.add(new CompiledStep(tech, preset, 0));
        estimatedTotalSec = preset.totalDurationSec();
    }

    public void loadFlow(FlowSequence flow) {
        steps.clear();
        int total = 0;
        for (FlowSequence.Step s : flow.steps) {
            BreathTechnique t = TechniqueCatalog.getTechnique(s.techniqueId);
            if (t == null) continue;
            TimingPreset p = t.getPreset(s.suggestedLevel);
            steps.add(new CompiledStep(t, p, s.durationSec));
            total += s.durationSec;
        }
        estimatedTotalSec = Math.max(1, total);
    }

    public void start() {
        if (steps.isEmpty()) return;
        running = true;
        paused = false;
        stepIdx = 0;
        roundInStep = 1;
        totalRoundsCompleted = 0;
        stepElapsedSec = 0f;
        totalElapsedSec = 0f;
        lastWholeSecLeft = -1;
        pendingAfterGap = null;
        preCueFiredThisPhase = false;

        if (prepareEnabled) {
            CompiledStep first = steps.get(0);
            nostrilSide = first.tech.alternateNostril ? NostrilSide.LEFT : NostrilSide.NONE;
            currentPhase = BreathPhase.PREPARE;
            currentPhaseDurSec = PREPARE_DURATION_SEC;
            currentPhaseElapsedSec = 0f;
            listener.onPrepareStarted();
        } else {
            beginStep(0);
        }
        lastTickMs = SystemClock.elapsedRealtime();
        handler.post(ticker);
    }

    public void togglePause() {
        if (!running) return;
        paused = !paused;
        if (!paused) {
            lastTickMs = SystemClock.elapsedRealtime();
            handler.post(ticker);
        } else {
            handler.removeCallbacks(ticker);
            emitSnapshot(0);
        }
    }

    public boolean isPaused() { return paused; }
    public boolean isRunning() { return running; }
    public int getElapsedSec() { return Math.round(totalElapsedSec); }
    public int getRoundsCompleted() { return totalRoundsCompleted; }

    public void stop() {
        running = false;
        paused = false;
        handler.removeCallbacks(ticker);
    }

    private void beginStep(int idx) {
        stepIdx = idx;
        roundInStep = 1;
        stepElapsedSec = 0f;
        CompiledStep cs = steps.get(idx);
        nostrilSide = cs.tech.alternateNostril ? NostrilSide.LEFT : NostrilSide.NONE;
        enterPhase(BreathPhase.INHALE);
    }

    private void advance(float dt) {
        currentPhaseElapsedSec += dt;
        if (currentPhase != BreathPhase.PREPARE && currentPhase != BreathPhase.TRANSITION_GAP) {
            stepElapsedSec += dt;
            totalElapsedSec += dt;
        }

        // PRE_CUE anticipation firing ~1.15s before next phase starts
        if (voiceTimingMode == VoiceTimingMode.PRE_CUE
                && !preCueFiredThisPhase
                && currentPhase != BreathPhase.TRANSITION_GAP
                && currentPhaseDurSec >= 2.2f) {
            float rem = currentPhaseDurSec - currentPhaseElapsedSec;
            if (rem <= PRE_CUE_LEAD_SEC && rem > 0.1f) {
                NextInfo ni = peekNext();
                if (ni != null && !ni.finishesAll) {
                    preCueFiredThisPhase = true;
                    CompiledStep cs = steps.get(stepIdx);
                    boolean upBandha = bandhaCueEnabled && cs.tech.supportsBandha
                            && (ni.phase == BreathPhase.HOLD_FULL || ni.phase == BreathPhase.INHALE);
                    listener.onPreCue(ni.phase, ni.nostril, upBandha, ni.round);
                }
            }
        }

        while (running && currentPhaseElapsedSec >= currentPhaseDurSec) {
            currentPhaseElapsedSec -= currentPhaseDurSec;
            moveToNextPhase();
        }

        if (!running) return;

        float rem = Math.max(0f, currentPhaseDurSec - currentPhaseElapsedSec);
        int wholeLeft = (int) Math.ceil(rem);
        int countdownFired = 0;
        if (wholeLeft != lastWholeSecLeft) {
            lastWholeSecLeft = wholeLeft;
            if (currentPhase != BreathPhase.PREPARE && currentPhase != BreathPhase.TRANSITION_GAP
                    && currentPhaseDurSec >= 5f && wholeLeft >= 1 && wholeLeft <= 3) {
                countdownFired = wholeLeft;
            }
        }
        emitSnapshot(countdownFired);
    }

    private NextInfo peekNext() {
        if (currentPhase == BreathPhase.PREPARE) {
            CompiledStep cs = steps.get(0);
            return new NextInfo(BreathPhase.INHALE, cs.tech.alternateNostril ? NostrilSide.LEFT : NostrilSide.NONE, 1, false);
        }
        CompiledStep cs = steps.get(stepIdx);
        TimingPreset eff = effectivePreset(cs, roundInStep);
        NostrilSide nextNostril = nostrilSide;
        switch (currentPhase) {
            case INHALE:
                if (eff.inhaleTopUpSec > 0.05f) return new NextInfo(BreathPhase.INHALE_TOP_UP, nextNostril, roundInStep, false);
                if (eff.holdFullSec > 0.05f) return new NextInfo(BreathPhase.HOLD_FULL, nextNostril, roundInStep, false);
                return new NextInfo(BreathPhase.EXHALE, nextNostril, roundInStep, false);
            case INHALE_TOP_UP:
                if (eff.holdFullSec > 0.05f) return new NextInfo(BreathPhase.HOLD_FULL, nextNostril, roundInStep, false);
                return new NextInfo(BreathPhase.EXHALE, nextNostril, roundInStep, false);
            case HOLD_FULL:
                if (cs.tech.alternateNostril) {
                    nextNostril = (nostrilSide == NostrilSide.LEFT) ? NostrilSide.RIGHT : NostrilSide.LEFT;
                }
                return new NextInfo(BreathPhase.EXHALE, nextNostril, roundInStep, false);
            case EXHALE:
                if (eff.holdEmptySec > 0.05f) return new NextInfo(BreathPhase.HOLD_EMPTY, nextNostril, roundInStep, false);
                break;
            default:
                break;
        }
        boolean stepDone = cs.targetDurationSec > 0
                ? stepElapsedSec >= cs.targetDurationSec
                : roundInStep >= cs.preset.defaultRounds;
        if (stepDone) {
            if (stepIdx + 1 < steps.size()) {
                CompiledStep nextStep = steps.get(stepIdx + 1);
                return new NextInfo(BreathPhase.INHALE,
                        nextStep.tech.alternateNostril ? NostrilSide.LEFT : NostrilSide.NONE, 1, false);
            }
            return new NextInfo(BreathPhase.REST, NostrilSide.NONE, roundInStep, true);
        }
        return new NextInfo(BreathPhase.INHALE, nextNostril, roundInStep + 1, false);
    }

    private void moveToNextPhase() {
        if (currentPhase == BreathPhase.PREPARE) {
            beginStep(0);
            return;
        }
        if (currentPhase == BreathPhase.TRANSITION_GAP && pendingAfterGap != null) {
            BreathPhase target = pendingAfterGap;
            nostrilSide = pendingNostrilAfterGap;
            pendingAfterGap = null;
            enterPhase(target);
            return;
        }

        CompiledStep cs = steps.get(stepIdx);
        TimingPreset eff = effectivePreset(cs, roundInStep);
        BreathPhase next = null;
        NostrilSide nextNostril = nostrilSide;
        switch (currentPhase) {
            case INHALE:
                if (eff.inhaleTopUpSec > 0.05f) next = BreathPhase.INHALE_TOP_UP;
                else if (eff.holdFullSec > 0.05f) next = BreathPhase.HOLD_FULL;
                else next = BreathPhase.EXHALE;
                break;
            case INHALE_TOP_UP:
                if (eff.holdFullSec > 0.05f) next = BreathPhase.HOLD_FULL;
                else next = BreathPhase.EXHALE;
                break;
            case HOLD_FULL:
                if (cs.tech.alternateNostril) {
                    nextNostril = (nostrilSide == NostrilSide.LEFT) ? NostrilSide.RIGHT : NostrilSide.LEFT;
                }
                next = BreathPhase.EXHALE;
                break;
            case EXHALE:
                if (eff.holdEmptySec > 0.05f) next = BreathPhase.HOLD_EMPTY;
                else {
                    finishRound();
                    return;
                }
                break;
            case HOLD_EMPTY:
            default:
                finishRound();
                return;
        }

        if (voiceTimingMode == VoiceTimingMode.PAUSE_GAP && eff.cycleSeconds() >= 6f) {
            enterGap(next, nextNostril, roundInStep);
        } else {
            nostrilSide = nextNostril;
            enterPhase(next);
        }
    }

    private void finishRound() {
        totalRoundsCompleted++;
        CompiledStep cs = steps.get(stepIdx);
        boolean stepDone = cs.targetDurationSec > 0
                ? stepElapsedSec >= cs.targetDurationSec
                : roundInStep >= cs.preset.defaultRounds;

        if (stepDone) {
            if (stepIdx + 1 < steps.size()) {
                if (voiceTimingMode == VoiceTimingMode.PAUSE_GAP) {
                    stepIdx++;
                    roundInStep = 1;
                    stepElapsedSec = 0f;
                    CompiledStep ncs = steps.get(stepIdx);
                    enterGap(BreathPhase.INHALE, ncs.tech.alternateNostril ? NostrilSide.LEFT : NostrilSide.NONE, 1);
                } else {
                    beginStep(stepIdx + 1);
                }
            } else {
                running = false;
                handler.removeCallbacks(ticker);
                emitSnapshot(0);
                listener.onCompleted(Math.round(totalElapsedSec), totalRoundsCompleted);
            }
        } else {
            roundInStep++;
            if (voiceTimingMode == VoiceTimingMode.PAUSE_GAP && cs.preset.cycleSeconds() >= 6f) {
                enterGap(BreathPhase.INHALE, nostrilSide, roundInStep);
            } else {
                enterPhase(BreathPhase.INHALE);
            }
        }
    }

    private void enterGap(BreathPhase target, NostrilSide targetNostril, int targetRound) {
        currentPhase = BreathPhase.TRANSITION_GAP;
        pendingAfterGap = target;
        pendingNostrilAfterGap = targetNostril;
        currentPhaseElapsedSec = 0f;
        currentPhaseDurSec = PAUSE_GAP_SEC;
        preCueFiredThisPhase = true;
        CompiledStep cs = steps.get(stepIdx);
        boolean upBandha = bandhaCueEnabled && cs.tech.supportsBandha
                && (target == BreathPhase.HOLD_FULL || target == BreathPhase.INHALE);
        listener.onPreCue(target, targetNostril, upBandha, targetRound);
    }

    private void enterPhase(BreathPhase phase) {
        currentPhase = phase;
        currentPhaseElapsedSec = 0f;
        lastWholeSecLeft = -1;
        preCueFiredThisPhase = false;
        CompiledStep cs = steps.get(stepIdx);
        TimingPreset eff = effectivePreset(cs, roundInStep);
        switch (phase) {
            case INHALE: currentPhaseDurSec = Math.max(0.4f, eff.inhaleSec); break;
            case INHALE_TOP_UP: currentPhaseDurSec = Math.max(0.4f, eff.inhaleTopUpSec); break;
            case HOLD_FULL: currentPhaseDurSec = Math.max(0.4f, eff.holdFullSec); break;
            case EXHALE: currentPhaseDurSec = Math.max(0.4f, eff.exhaleSec); break;
            case HOLD_EMPTY: currentPhaseDurSec = Math.max(0.4f, eff.holdEmptySec); break;
            default: currentPhaseDurSec = 1f; break;
        }
        boolean bandha = bandhaCueEnabled && cs.tech.supportsBandha
                && (phase == BreathPhase.HOLD_FULL || phase == BreathPhase.INHALE);
        listener.onPhaseChanged(phase, nostrilSide, bandha, roundInStep);
    }

    private TimingPreset effectivePreset(CompiledStep cs, int round) {
        TimingPreset p = cs.preset;
        if (cs.tech.progressiveSlowdown) {
            float prog = Math.min(1f, (round - 1f) / Math.max(1f, Math.min(12f, p.defaultRounds * 0.6f)));
            float ex = 4.0f + (p.exhaleSec - 4.0f) * prog;
            float hf = p.holdFullSec * prog;
            return new TimingPreset(p.inhaleSec, p.inhaleTopUpSec, hf, ex, p.holdEmptySec, p.defaultRounds);
        }
        if (rampUpEnabled && p.holdFullSec >= 4f && p.defaultRounds >= 4 && round <= 2 && cs.targetDurationSec == 0) {
            float factor = (round == 1) ? 0.65f : 0.82f;
            return new TimingPreset(
                    Math.max(2f, p.inhaleSec * factor),
                    p.inhaleTopUpSec,
                    Math.max(2f, p.holdFullSec * factor),
                    Math.max(2f, p.exhaleSec * factor),
                    p.holdEmptySec > 0f ? Math.max(1f, p.holdEmptySec * factor) : 0f,
                    p.defaultRounds
            );
        }
        return p;
    }

    private void emitSnapshot(int countdownFired) {
        if (steps.isEmpty()) return;
        CompiledStep cs = steps.get(stepIdx);
        float pProg = Math.max(0f, Math.min(1f, currentPhaseElapsedSec / Math.max(0.1f, currentPhaseDurSec)));
        float eased = (float) (0.5 - 0.5 * Math.cos(Math.PI * pProg));
        float orbScale;
        switch (currentPhase) {
            case PREPARE:
                orbScale = 0.20f + 0.08f * (float) Math.sin(pProg * Math.PI * 2.0);
                break;
            case TRANSITION_GAP:
                orbScale = lastOrbScale;
                break;
            case INHALE:
                orbScale = cs.preset.inhaleTopUpSec > 0f ? 0.12f + 0.68f * eased : 0.12f + 0.88f * eased;
                break;
            case INHALE_TOP_UP:
                orbScale = 0.80f + 0.20f * eased;
                break;
            case HOLD_FULL:
                orbScale = 1.0f;
                break;
            case EXHALE:
                orbScale = 1.0f - 0.88f * eased;
                break;
            case HOLD_EMPTY:
            default:
                orbScale = 0.12f;
                break;
        }
        lastOrbScale = orbScale;
        boolean bandha = bandhaCueEnabled && cs.tech.supportsBandha
                && (currentPhase == BreathPhase.HOLD_FULL || currentPhase == BreathPhase.INHALE);
        boolean ramping = rampUpEnabled && cs.preset.holdFullSec >= 4f && roundInStep <= 2 && cs.targetDurationSec == 0;
        int totalRounds = cs.targetDurationSec > 0
                ? Math.max(1, Math.round(cs.targetDurationSec / Math.max(1f, cs.preset.cycleSeconds())))
                : cs.preset.defaultRounds;
        float sProg = Math.max(0f, Math.min(1f, totalElapsedSec / Math.max(1f, estimatedTotalSec)));

        Snapshot snap = new Snapshot(
                cs.tech, stepIdx, steps.size(),
                currentPhase, pendingAfterGap, pProg, Math.max(0f, currentPhaseDurSec - currentPhaseElapsedSec),
                currentPhaseDurSec, orbScale,
                Math.min(roundInStep, totalRounds), totalRounds,
                Math.round(totalElapsedSec), estimatedTotalSec, sProg,
                pendingAfterGap != null ? pendingNostrilAfterGap : nostrilSide,
                bandha, ramping, paused, !running, countdownFired
        );
        listener.onTick(snap);
    }
}
