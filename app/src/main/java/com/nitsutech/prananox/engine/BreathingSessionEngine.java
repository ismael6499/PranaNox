package com.nitsutech.prananox.engine;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.model.BreathPhase;
import com.nitsutech.prananox.model.BreathTechnique;
import com.nitsutech.prananox.model.BreathTechnique.TimingPreset;
import com.nitsutech.prananox.model.FlowSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java breathing session engine with monotonic timing, supporting:
 * - Single technique or chained Flow sequences
 * - Double inhale (Physiological Sigh)
 * - Auto ramp-up on first 3 rounds
 * - Progressive exhale slowdown for Sleep mode
 * - Nadi Shodhana L/R alternating nostril tracking
 * - Mula Bandha upward focus cue flag
 */
public class BreathingSessionEngine {
    public enum NostrilSide { NONE, LEFT, RIGHT }

    public static class Snapshot {
        public final BreathTechnique technique;
        public final int stepIndex;
        public final int totalSteps;
        public final BreathPhase phase;
        public final float phaseProgress;      // 0..1 within current phase
        public final float phaseRemainingSec;
        public final float phaseDurationSec;
        public final float orbScale;           // 0..1 visual lung fullness
        public final int round;                // 1-indexed
        public final int totalRounds;
        public final int elapsedTotalSec;
        public final int estimatedTotalSec;
        public final float sessionProgress;    // 0..1
        public final NostrilSide nostril;
        public final boolean bandhaCueActive;
        public final boolean rampUpActive;
        public final boolean paused;
        public final boolean finished;
        public final int wholeSecondChanged;   // >0 when countdown tick fires

        public Snapshot(BreathTechnique technique, int stepIndex, int totalSteps,
                        BreathPhase phase, float phaseProgress, float phaseRemainingSec,
                        float phaseDurationSec, float orbScale, int round, int totalRounds,
                        int elapsedTotalSec, int estimatedTotalSec, float sessionProgress,
                        NostrilSide nostril, boolean bandhaCueActive, boolean rampUpActive,
                        boolean paused, boolean finished, int wholeSecondChanged) {
            this.technique = technique;
            this.stepIndex = stepIndex;
            this.totalSteps = totalSteps;
            this.phase = phase;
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
        void onPhaseChanged(BreathPhase newPhase, NostrilSide nostril, boolean bandhaActive);
        void onCompleted(int elapsedSec, int roundsCompleted);
    }

    private static class CompiledStep {
        final BreathTechnique tech;
        final TimingPreset preset;
        final int targetDurationSec; // >0 for flow step

        CompiledStep(BreathTechnique tech, TimingPreset preset, int targetDurationSec) {
            this.tech = tech;
            this.preset = preset;
            this.targetDurationSec = targetDurationSec;
        }
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Listener listener;
    private final List<CompiledStep> steps = new ArrayList<>();
    private final boolean rampUpEnabled;
    private final boolean bandhaCueEnabled;

    private boolean running = false;
    private boolean paused = false;
    private int stepIdx = 0;
    private int roundInStep = 1;
    private int totalRoundsCompleted = 0;
    private BreathPhase currentPhase = BreathPhase.INHALE;
    private float currentPhaseDurSec = 4f;
    private float currentPhaseElapsedSec = 0f;
    private float stepElapsedSec = 0f;
    private float totalElapsedSec = 0f;
    private int estimatedTotalSec = 60;
    private int lastWholeSecLeft = -1;
    private long lastTickMs = 0L;
    private NostrilSide nostrilSide = NostrilSide.NONE;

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

    public BreathingSessionEngine(Listener listener, boolean rampUpEnabled, boolean bandhaCueEnabled) {
        this.listener = listener;
        this.rampUpEnabled = rampUpEnabled;
        this.bandhaCueEnabled = bandhaCueEnabled;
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
        beginStep(0);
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
        stepElapsedSec += dt;
        totalElapsedSec += dt;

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
            if (currentPhaseDurSec >= 5f && wholeLeft >= 1 && wholeLeft <= 3) {
                countdownFired = wholeLeft;
            }
        }
        emitSnapshot(countdownFired);
    }

    private void moveToNextPhase() {
        CompiledStep cs = steps.get(stepIdx);
        TimingPreset eff = effectivePreset(cs, roundInStep);

        BreathPhase next = null;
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
                    nostrilSide = (nostrilSide == NostrilSide.LEFT) ? NostrilSide.RIGHT : NostrilSide.LEFT;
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
        enterPhase(next);
    }

    private void finishRound() {
        totalRoundsCompleted++;
        CompiledStep cs = steps.get(stepIdx);
        boolean stepDone;
        if (cs.targetDurationSec > 0) {
            stepDone = stepElapsedSec >= cs.targetDurationSec;
        } else {
            stepDone = roundInStep >= cs.preset.defaultRounds;
        }

        if (stepDone) {
            if (stepIdx + 1 < steps.size()) {
                beginStep(stepIdx + 1);
            } else {
                running = false;
                handler.removeCallbacks(ticker);
                emitSnapshot(0);
                listener.onCompleted(Math.round(totalElapsedSec), totalRoundsCompleted);
            }
        } else {
            roundInStep++;
            enterPhase(BreathPhase.INHALE);
        }
    }

    private void enterPhase(BreathPhase phase) {
        currentPhase = phase;
        currentPhaseElapsedSec = 0f;
        lastWholeSecLeft = -1;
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
        listener.onPhaseChanged(phase, nostrilSide, bandha);
    }

    private TimingPreset effectivePreset(CompiledStep cs, int round) {
        TimingPreset p = cs.preset;
        // Progressive sleep slowdown: gradually stretch exhale from 4s -> target exhale
        if (cs.tech.progressiveSlowdown) {
            float prog = Math.min(1f, (round - 1f) / Math.max(1f, Math.min(12f, p.defaultRounds * 0.6f)));
            float ex = 4.0f + (p.exhaleSec - 4.0f) * prog;
            float hf = p.holdFullSec * prog;
            return new TimingPreset(p.inhaleSec, p.inhaleTopUpSec, hf, ex, p.holdEmptySec, p.defaultRounds);
        }
        // Safe auto ramp-up for techniques with holds >= 4s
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
        boolean bandha = bandhaCueEnabled && cs.tech.supportsBandha
                && (currentPhase == BreathPhase.HOLD_FULL || currentPhase == BreathPhase.INHALE);
        boolean ramping = rampUpEnabled && cs.preset.holdFullSec >= 4f && roundInStep <= 2 && cs.targetDurationSec == 0;
        int totalRounds = cs.targetDurationSec > 0
                ? Math.max(1, Math.round(cs.targetDurationSec / Math.max(1f, cs.preset.cycleSeconds())))
                : cs.preset.defaultRounds;
        float sProg = Math.max(0f, Math.min(1f, totalElapsedSec / Math.max(1f, estimatedTotalSec)));

        Snapshot snap = new Snapshot(
                cs.tech, stepIdx, steps.size(),
                currentPhase, pProg, Math.max(0f, currentPhaseDurSec - currentPhaseElapsedSec),
                currentPhaseDurSec, orbScale,
                Math.min(roundInStep, totalRounds), totalRounds,
                Math.round(totalElapsedSec), estimatedTotalSec, sProg,
                nostrilSide, bandha, ramping,
                paused, !running, countdownFired
        );
        listener.onTick(snap);
    }
}
