package com.nitsutech.prananox.audio;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import com.nitsutech.prananox.model.BreathPhase;

public class HapticGuide {
    private final Vibrator vibrator;
    private volatile boolean enabled = true;

    public HapticGuide(Context context) {
        Vibrator v = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vm = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (vm != null) v = vm.getDefaultVibrator();
        } else {
            v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        }
        this.vibrator = v;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void pulsePhase(BreathPhase phase, boolean bandhaActive) {
        if (!enabled || vibrator == null || !vibrator.hasVibrator()) return;
        try {
            long[] timings;
            int[] amps;
            switch (phase) {
                case INHALE:
                    timings = new long[]{0, 45, 55, 70};
                    amps = new int[]{0, 90, 0, 145};
                    break;
                case INHALE_TOP_UP:
                    timings = new long[]{0, 55};
                    amps = new int[]{0, 175};
                    break;
                case HOLD_FULL:
                    if (bandhaActive) {
                        timings = new long[]{0, 65, 90, 65};
                        amps = new int[]{0, 130, 0, 165};
                    } else {
                        timings = new long[]{0, 50, 80, 50};
                        amps = new int[]{0, 110, 0, 110};
                    }
                    break;
                case EXHALE:
                    timings = new long[]{0, 130};
                    amps = new int[]{0, 95};
                    break;
                case HOLD_EMPTY:
                    timings = new long[]{0, 35};
                    amps = new int[]{0, 65};
                    break;
                default:
                    return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator.hasAmplitudeControl()) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1));
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1));
            } else {
                vibrator.vibrate(timings, -1);
            }
        } catch (Exception ignored) {}
    }

    public void pulseComplete() {
        if (!enabled || vibrator == null || !vibrator.hasVibrator()) return;
        try {
            long[] timings = new long[]{0, 80, 90, 80, 90, 140};
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1));
            } else {
                vibrator.vibrate(timings, -1);
            }
        } catch (Exception ignored) {}
    }

    public void cancel() {
        try {
            if (vibrator != null) vibrator.cancel();
        } catch (Exception ignored) {}
    }
}
