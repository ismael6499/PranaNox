package com.nitsutech.prananox.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.nitsutech.prananox.R;
import com.nitsutech.prananox.audio.HapticGuide;
import com.nitsutech.prananox.audio.SoundSynthesizer;
import com.nitsutech.prananox.audio.VoiceGuide;
import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.engine.BreathingSessionEngine;
import com.nitsutech.prananox.model.AmbientMode;
import com.nitsutech.prananox.model.BreathCategory;
import com.nitsutech.prananox.model.BreathPhase;
import com.nitsutech.prananox.model.BreathTechnique;
import com.nitsutech.prananox.model.BreathTechnique.TimingPreset;
import com.nitsutech.prananox.model.CueMode;
import com.nitsutech.prananox.model.FlowSequence;
import com.nitsutech.prananox.model.SessionRecord;
import com.nitsutech.prananox.model.VoiceGender;
import com.nitsutech.prananox.model.VoiceTimingMode;
import com.nitsutech.prananox.service.SessionAudioService;
import com.nitsutech.prananox.ui.view.BreathingOrbView;
import com.nitsutech.prananox.widget.PranaWidgetProvider;

import java.util.Locale;

public class SessionFragment extends Fragment implements BreathingSessionEngine.Listener {
    private static final String ARG_ID = "arg_id";
    private static final String ARG_IS_FLOW = "arg_is_flow";
    private static final String ARG_IN = "arg_in";
    private static final String ARG_TOP = "arg_top";
    private static final String ARG_HF = "arg_hf";
    private static final String ARG_EX = "arg_ex";
    private static final String ARG_HE = "arg_he";
    private static final String ARG_ROUNDS = "arg_rounds";
    private static final String ARG_RESCUE_MODE = "arg_rescue_mode";

    private PranaRepository repo;
    private SoundSynthesizer synth;
    private HapticGuide haptics;
    private VoiceGuide voiceGuide;
    private BreathingSessionEngine engine;

    private String itemId;
    private boolean isFlow;
    private BreathCategory category = BreathCategory.COHERENCE;
    private CueMode activeCue;
    private AmbientMode activeAmbient;
    private VoiceGender activeGender;
    private VoiceTimingMode activeTiming;
    private boolean rescueMode = false;
    private boolean nightMode = false;
    private float originalBrightness = -1f;
    private int preScore = 0;
    private boolean savedRecord = false;
    private boolean sessionStarted = false;

    private View rootBg;
    private BreathingOrbView orbView;
    private TextView titleView;
    private TextView stepBadge;
    private TextView nostrilBadge;
    private TextView bandhaBadge;
    private TextView rampBadge;
    private TextView roundText;
    private TextView timerText;
    private ImageButton pauseBtn;
    private ImageButton nightBtn;
    private TextView cueSummary;

    public static SessionFragment forTechnique(String techId, TimingPreset preset) {
        SessionFragment f = new SessionFragment();
        Bundle b = new Bundle();
        b.putString(ARG_ID, techId);
        b.putBoolean(ARG_IS_FLOW, false);
        b.putFloat(ARG_IN, preset.inhaleSec);
        b.putFloat(ARG_TOP, preset.inhaleTopUpSec);
        b.putFloat(ARG_HF, preset.holdFullSec);
        b.putFloat(ARG_EX, preset.exhaleSec);
        b.putFloat(ARG_HE, preset.holdEmptySec);
        b.putInt(ARG_ROUNDS, preset.defaultRounds);
        f.setArguments(b);
        return f;
    }

    public static SessionFragment forFlow(String flowId) {
        return forFlow(flowId, false);
    }

    public static SessionFragment forFlow(String flowId, boolean rescueMode) {
        SessionFragment f = new SessionFragment();
        Bundle b = new Bundle();
        b.putString(ARG_ID, flowId);
        b.putBoolean(ARG_IS_FLOW, true);
        b.putBoolean(ARG_RESCUE_MODE, rescueMode);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_session, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = PranaRepository.getInstance(requireContext());
        synth = new SoundSynthesizer();
        haptics = new HapticGuide(requireContext());
        haptics.setEnabled(repo.isHapticsEnabled());
        voiceGuide = new VoiceGuide(requireContext());

        Bundle args = requireArguments();
        itemId = args.getString(ARG_ID, TechniqueCatalog.TECH_BOX);
        isFlow = args.getBoolean(ARG_IS_FLOW, false);
        rescueMode = args.getBoolean(ARG_RESCUE_MODE, false);

        rootBg = view.findViewById(R.id.session_root);
        orbView = view.findViewById(R.id.session_orb);
        titleView = view.findViewById(R.id.session_title);
        stepBadge = view.findViewById(R.id.session_step_badge);
        nostrilBadge = view.findViewById(R.id.session_nostril_badge);
        bandhaBadge = view.findViewById(R.id.session_bandha_badge);
        rampBadge = view.findViewById(R.id.session_ramp_badge);
        roundText = view.findViewById(R.id.session_round_text);
        timerText = view.findViewById(R.id.session_timer_text);
        pauseBtn = view.findViewById(R.id.btn_session_pause);
        nightBtn = view.findViewById(R.id.btn_session_night);
        cueSummary = view.findViewById(R.id.session_audio_summary);

        activeCue = repo.getCueMode();
        activeAmbient = repo.getAmbientMode();
        activeGender = repo.getVoiceGender();
        activeTiming = repo.getVoiceTimingMode();
        voiceGuide.setGender(activeGender);

        engine = new BreathingSessionEngine(this,
                new BreathingSessionEngine.DurationResolver() {
                    @Override
                    public float getPrepareDurationSec() {
                        if (activeCue != CueMode.VOICE_GUIDE || voiceGuide == null) return 2.2f;
                        return voiceGuide.getClipDurationMs("prepare") / 1000f;
                    }

                    @Override
                    public float getCueDurationSec(BreathPhase phase, BreathingSessionEngine.NostrilSide nostril,
                                                   boolean bandha, int round, boolean forceShort) {
                        if (activeCue != CueMode.VOICE_GUIDE || voiceGuide == null) return 0.5f;
                        boolean detailed = !forceShort && round <= 1;
                        String key = clipKeyForPhase(phase, nostril, bandha, detailed);
                        return voiceGuide.getClipDurationMs(key) / 1000f;
                    }
                },
                repo.isRampUpEnabled(),
                repo.isBandhaCueEnabled(),
                repo.isPrepareEnabled(),
                activeTiming);
        if (isFlow) {
            FlowSequence flow = TechniqueCatalog.getFlow(itemId);
            if (flow != null) {
                category = flow.category;
                titleView.setText(flow.titleRes);
                if (activeAmbient == AmbientMode.NONE && flow.defaultAmbient != AmbientMode.NONE) {
                    activeAmbient = flow.defaultAmbient;
                }
                if (flow.autoNightMode && repo.isAutoNightSleep()) {
                    nightMode = true;
                }
                engine.loadFlow(flow);
            }
        } else {
            BreathTechnique tech = TechniqueCatalog.getTechnique(itemId);
            if (tech != null) {
                category = tech.category;
                titleView.setText(tech.titleRes);
                if (activeAmbient == AmbientMode.NONE && tech.defaultAmbient != AmbientMode.NONE) {
                    activeAmbient = tech.defaultAmbient;
                }
                if (tech.category == BreathCategory.SLEEP && repo.isAutoNightSleep()) {
                    nightMode = true;
                }
                TimingPreset preset = new TimingPreset(
                        args.getFloat(ARG_IN, tech.beginner.inhaleSec),
                        args.getFloat(ARG_TOP, tech.beginner.inhaleTopUpSec),
                        args.getFloat(ARG_HF, tech.beginner.holdFullSec),
                        args.getFloat(ARG_EX, tech.beginner.exhaleSec),
                        args.getFloat(ARG_HE, tech.beginner.holdEmptySec),
                        args.getInt(ARG_ROUNDS, tech.beginner.defaultRounds)
                );
                engine.loadSingle(tech, preset);
            }
        }

        orbView.setAccentColor(category.accentColor);
        applyNightMode(nightMode);
        updateAudioSummary();

        view.findViewById(R.id.btn_session_close).setOnClickListener(v -> requestExitWithConfirm());
        view.findViewById(R.id.btn_session_audio).setOnClickListener(v -> showAudioMixerSheet());
        cueSummary.setOnClickListener(v -> showAudioMixerSheet());
        pauseBtn.setOnClickListener(v -> {
            if (!sessionStarted) return;
            engine.togglePause();
            boolean paused = engine.isPaused();
            synth.setPaused(paused);
            if (paused) voiceGuide.stopSpeaking();
            pauseBtn.setImageResource(paused ? R.drawable.ic_play : R.drawable.ic_pause);
        });
        nightBtn.setOnClickListener(v -> applyNightMode(!nightMode));

        requireActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (repo.isCheckInPromptEnabled() && !nightMode && !rescueMode) {
            promptScoreDialog(true, this::beginSession);
        } else {
            beginSession();
        }
    }

    private void beginSession() {
        if (!isAdded() || sessionStarted) return;
        sessionStarted = true;
        synth.setConfig(activeCue, activeAmbient, repo.getCueVolume(), repo.getAmbientVolume());
        voiceGuide.setEnabled(activeCue == CueMode.VOICE_GUIDE);
        voiceGuide.setVolume(repo.getCueVolume());
        synth.start();
        startAudioService();
        engine.start();
    }

    private void startAudioService() {
        try {
            Intent i = new Intent(requireContext(), SessionAudioService.class);
            i.setAction(SessionAudioService.ACTION_START);
            i.putExtra(SessionAudioService.EXTRA_TITLE, titleView.getText().toString());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                requireContext().startForegroundService(i);
            } else {
                requireContext().startService(i);
            }
        } catch (Exception ignored) {}
    }

    private void stopAudioService() {
        try {
            Intent i = new Intent(requireContext(), SessionAudioService.class);
            i.setAction(SessionAudioService.ACTION_STOP);
            requireContext().startService(i);
        } catch (Exception ignored) {}
    }

    private void applyNightMode(boolean enable) {
        nightMode = enable;
        orbView.setNightMode(enable);
        rootBg.setBackgroundColor(0xFF000000);
        int textColor = enable ? 0xFFC45B3E : 0xFFEAEAEA;
        titleView.setTextColor(textColor);
        roundText.setTextColor(enable ? 0xFF94412B : 0xFF8C92A4);
        timerText.setTextColor(enable ? 0xFF94412B : 0xFF8C92A4);
        nightBtn.setAlpha(enable ? 1f : 0.65f);

        if (repo.isAutoDimSleep() && getActivity() != null) {
            WindowManager.LayoutParams lp = requireActivity().getWindow().getAttributes();
            if (enable) {
                if (originalBrightness < 0f) originalBrightness = lp.screenBrightness;
                lp.screenBrightness = 0.04f;
            } else {
                lp.screenBrightness = originalBrightness >= 0f ? originalBrightness : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
            }
            requireActivity().getWindow().setAttributes(lp);
        }
    }

    private void updateAudioSummary() {
        String cueName = getString(SettingsFragment.cueModeLabel(activeCue));
        String ambName = getString(SettingsFragment.ambientModeLabel(activeAmbient));
        if (activeAmbient == AmbientMode.NONE) {
            cueSummary.setText(cueName);
        } else {
            cueSummary.setText(cueName + "  •  " + ambName);
        }
    }

    @Override
    public void onTick(BreathingSessionEngine.Snapshot s) {
        if (!isAdded()) return;
        if (s.phase == BreathPhase.PREPARE) {
            String prepSec = String.valueOf(Math.max(1, (int) Math.ceil(s.phaseRemainingSec)));
            orbView.updateState(s.orbScale, s.phaseProgress, s.phase, false, prepSec, getString(R.string.phase_prepare));
        } else if (s.phase == BreathPhase.TRANSITION_GAP) {
            String nextTxt = s.upcomingPhase != null ? phaseLabel(s.upcomingPhase) : "";
            orbView.updateState(s.orbScale, 0f, s.phase, s.bandhaCueActive, "·", nextTxt);
        } else {
            String phaseText = phaseLabel(s.phase);
            String remText = String.valueOf(Math.max(1, (int) Math.ceil(s.phaseRemainingSec)));
            orbView.updateState(s.orbScale, s.phaseProgress, s.phase, s.bandhaCueActive, remText, phaseText);
        }
        synth.updateBreathState(s.phase, s.phaseProgress, s.sessionProgress);

        if (s.wholeSecondChanged > 0) {
            synth.triggerCountdownTick();
        }

        if (s.totalSteps > 1) {
            stepBadge.setVisibility(View.VISIBLE);
            stepBadge.setText(getString(R.string.session_step_fmt,
                    s.stepIndex + 1, s.totalSteps, getString(s.technique.titleRes)));
        } else {
            stepBadge.setVisibility(View.GONE);
        }

        if (s.nostril == BreathingSessionEngine.NostrilSide.LEFT) {
            nostrilBadge.setVisibility(View.VISIBLE);
            if (s.phase == BreathPhase.HOLD_FULL) {
                nostrilBadge.setText(R.string.nostril_hold_both);
            } else if (s.phase == BreathPhase.EXHALE) {
                nostrilBadge.setText(R.string.nostril_exhale_left);
            } else {
                nostrilBadge.setText(R.string.nostril_inhale_left);
            }
        } else if (s.nostril == BreathingSessionEngine.NostrilSide.RIGHT) {
            nostrilBadge.setVisibility(View.VISIBLE);
            if (s.phase == BreathPhase.HOLD_FULL) {
                nostrilBadge.setText(R.string.nostril_hold_both);
            } else if (s.phase == BreathPhase.EXHALE) {
                nostrilBadge.setText(R.string.nostril_exhale_right);
            } else {
                nostrilBadge.setText(R.string.nostril_inhale_right);
            }
        } else {
            nostrilBadge.setVisibility(View.GONE);
        }

        bandhaBadge.setVisibility(s.bandhaCueActive ? View.VISIBLE : View.GONE);
        rampBadge.setVisibility(s.rampUpActive ? View.VISIBLE : View.GONE);

        roundText.setText(getString(R.string.session_round_fmt, s.round, s.totalRounds));
        timerText.setText(formatClock(s.elapsedTotalSec) + " / " + formatClock(s.estimatedTotalSec));
    }

    @Override
    public void onPrepareStarted() {
        if (!isAdded()) return;
        if (activeCue == CueMode.VOICE_GUIDE && voiceGuide != null) {
            voiceGuide.speakClip("prepare", getString(R.string.phase_prepare));
        }
    }

    @Override
    public void onPreCue(BreathPhase upcomingPhase, BreathingSessionEngine.NostrilSide upcomingNostril,
                         boolean upcomingBandha, int upcomingRound, boolean forceShort) {
        if (!isAdded()) return;
        if (activeCue == CueMode.VOICE_GUIDE && voiceGuide != null) {
            boolean detailed = !forceShort && upcomingRound <= 1;
            String clipKey = clipKeyForPhase(upcomingPhase, upcomingNostril, upcomingBandha, detailed);
            voiceGuide.speakClip(clipKey, fallbackTextForPhase(upcomingPhase, upcomingNostril, upcomingBandha));
        }
    }

    @Override
    public void onPhaseChanged(BreathPhase newPhase, BreathingSessionEngine.NostrilSide nostril,
                               boolean bandhaActive, int roundInStep, boolean forceShort) {
        if (!isAdded()) return;
        synth.triggerPhaseCue(newPhase);
        haptics.pulsePhase(newPhase, bandhaActive);
        if (activeCue == CueMode.VOICE_GUIDE && voiceGuide != null
                && activeTiming == VoiceTimingMode.IMMEDIATE) {
            boolean detailed = !forceShort && roundInStep <= 1;
            String clipKey = clipKeyForPhase(newPhase, nostril, bandhaActive, detailed);
            voiceGuide.speakClip(clipKey, fallbackTextForPhase(newPhase, nostril, bandhaActive));
        }
    }

    private String clipKeyForPhase(BreathPhase p, BreathingSessionEngine.NostrilSide nostril,
                                   boolean bandhaActive, boolean detailed) {
        if (nostril != BreathingSessionEngine.NostrilSide.NONE) {
            if (p == BreathPhase.INHALE) {
                if (detailed) {
                    return nostril == BreathingSessionEngine.NostrilSide.LEFT ? "inhale_left_long" : "inhale_right_long";
                }
                return nostril == BreathingSessionEngine.NostrilSide.LEFT ? "left_short" : "right_short";
            }
            if (p == BreathPhase.HOLD_FULL) {
                return detailed ? "hold_both_long" : "hold";
            }
            if (p == BreathPhase.EXHALE) {
                if (detailed) {
                    return nostril == BreathingSessionEngine.NostrilSide.LEFT ? "exhale_left_long" : "exhale_right_long";
                }
                return nostril == BreathingSessionEngine.NostrilSide.LEFT ? "exhale_left_short" : "exhale_right_short";
            }
        }
        switch (p) {
            case INHALE: return "inhale";
            case INHALE_TOP_UP: return "top_up";
            case HOLD_FULL: return (bandhaActive && detailed) ? "hold_bandha" : "hold";
            case EXHALE: return "exhale";
            case HOLD_EMPTY: return "hold_empty";
            default: return "";
        }
    }

    private String fallbackTextForPhase(BreathPhase p, BreathingSessionEngine.NostrilSide nostril, boolean bandhaActive) {
        if (nostril != BreathingSessionEngine.NostrilSide.NONE) {
            if (p == BreathPhase.INHALE) {
                return getString(nostril == BreathingSessionEngine.NostrilSide.LEFT
                        ? R.string.voice_inhale_left : R.string.voice_inhale_right);
            }
            if (p == BreathPhase.HOLD_FULL) {
                return getString(R.string.voice_hold_both);
            }
            if (p == BreathPhase.EXHALE) {
                return getString(nostril == BreathingSessionEngine.NostrilSide.LEFT
                        ? R.string.voice_exhale_left : R.string.voice_exhale_right);
            }
        }
        switch (p) {
            case INHALE: return getString(R.string.phase_inhale);
            case INHALE_TOP_UP: return getString(R.string.phase_top_up);
            case HOLD_FULL: return getString(bandhaActive ? R.string.voice_hold_bandha : R.string.phase_hold_full);
            case EXHALE: return getString(R.string.phase_exhale);
            case HOLD_EMPTY: return getString(R.string.phase_hold_empty);
            default: return "";
        }
    }

    @Override
    public void onCompleted(int elapsedSec, int roundsCompleted) {
        if (!isAdded()) return;
        synth.triggerSessionCompleteBell();
        haptics.pulseComplete();
        if (activeCue == CueMode.VOICE_GUIDE && voiceGuide != null) {
            voiceGuide.speakClip("complete", getString(R.string.session_complete_title));
        }
        synth.beginFadeOut();
        if (rescueMode) {
            saveCompletedRecord(elapsedSec, roundsCompleted, 0);
            cleanupSession();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openRescueComplete();
            }
            return;
        }
        if (repo.isCheckInPromptEnabled() && !nightMode) {
            promptScoreDialog(false, post -> {
                saveCompletedRecord(elapsedSec, roundsCompleted, post);
                exitToHost();
            });
        } else {
            saveCompletedRecord(elapsedSec, roundsCompleted, 0);
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.session_complete_title)
                    .setMessage(getString(R.string.session_complete_msg, formatClock(elapsedSec), roundsCompleted))
                    .setCancelable(false)
                    .setPositiveButton(R.string.done, (d, w) -> exitToHost())
                    .show();
        }
    }

    private void saveCompletedRecord(int elapsedSec, int rounds, int postScore) {
        if (savedRecord || elapsedSec < 15) return;
        savedRecord = true;
        long now = System.currentTimeMillis();
        SessionRecord rec = new SessionRecord(
                now,
                PranaRepository.dayKeyForMs(now),
                itemId,
                isFlow,
                category.key,
                elapsedSec,
                rounds,
                preScore,
                postScore
        );
        repo.addSession(rec);
        PranaWidgetProvider.refreshAll(requireContext());
    }

    public void requestExitWithConfirm() {
        if (!sessionStarted || engine.getElapsedSec() < 15) {
            exitToHost();
            return;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.exit_session_title)
                .setMessage(R.string.exit_session_msg)
                .setNegativeButton(R.string.continue_btn, null)
                .setNeutralButton(R.string.discard_exit, (d, w) -> exitToHost())
                .setPositiveButton(R.string.save_and_exit, (d, w) -> {
                    saveCompletedRecord(engine.getElapsedSec(), engine.getRoundsCompleted(), 0);
                    exitToHost();
                })
                .show();
    }

    private void exitToHost() {
        cleanupSession();
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).closeSession();
        }
    }

    private void showAudioMixerSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext(), R.style.Theme_PranaNox_Sheet);
        View sv = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_audio_mixer, null);
        TextView cueLabel = sv.findViewById(R.id.mix_cue_val);
        TextView ambLabel = sv.findViewById(R.id.mix_amb_val);
        TextView genderLabel = sv.findViewById(R.id.mix_gender_val);
        TextView timingLabel = sv.findViewById(R.id.mix_timing_val);
        androidx.appcompat.widget.SwitchCompat hapSwitch = sv.findViewById(R.id.mix_haptics_switch);
        SeekBar cueVol = sv.findViewById(R.id.mix_cue_vol);
        SeekBar ambVol = sv.findViewById(R.id.mix_amb_vol);
        TextView hpWarn = sv.findViewById(R.id.mix_headphones_note);

        cueLabel.setText(SettingsFragment.cueModeLabel(activeCue));
        ambLabel.setText(SettingsFragment.ambientModeLabel(activeAmbient));
        genderLabel.setText(activeGender == VoiceGender.MALE ? R.string.voice_male : R.string.voice_female);
        timingLabel.setText(SettingsFragment.voiceTimingLabel(activeTiming));
        hapSwitch.setChecked(repo.isHapticsEnabled());
        hpWarn.setVisibility(activeAmbient.requiresHeadphones ? View.VISIBLE : View.GONE);
        cueVol.setProgress(Math.round(repo.getCueVolume() * 100f));
        ambVol.setProgress(Math.round(repo.getAmbientVolume() * 100f));

        sv.findViewById(R.id.mix_btn_cue).setOnClickListener(v -> {
            CueMode[] vals = CueMode.values();
            activeCue = vals[(activeCue.ordinal() + 1) % vals.length];
            cueLabel.setText(SettingsFragment.cueModeLabel(activeCue));
            applyLiveAudio();
        });
        sv.findViewById(R.id.mix_btn_gender).setOnClickListener(v -> {
            activeGender = (activeGender == VoiceGender.FEMALE) ? VoiceGender.MALE : VoiceGender.FEMALE;
            genderLabel.setText(activeGender == VoiceGender.MALE ? R.string.voice_male : R.string.voice_female);
            repo.setVoiceGender(activeGender);
            applyLiveAudio();
        });
        sv.findViewById(R.id.mix_btn_timing).setOnClickListener(v -> {
            VoiceTimingMode[] vals = VoiceTimingMode.values();
            activeTiming = vals[(activeTiming.ordinal() + 1) % vals.length];
            timingLabel.setText(SettingsFragment.voiceTimingLabel(activeTiming));
            repo.setVoiceTimingMode(activeTiming);
            engine.setVoiceTimingMode(activeTiming);
        });
        sv.findViewById(R.id.mix_btn_amb).setOnClickListener(v -> {
            AmbientMode[] vals = AmbientMode.values();
            activeAmbient = vals[(activeAmbient.ordinal() + 1) % vals.length];
            ambLabel.setText(SettingsFragment.ambientModeLabel(activeAmbient));
            hpWarn.setVisibility(activeAmbient.requiresHeadphones ? View.VISIBLE : View.GONE);
            applyLiveAudio();
        });
        hapSwitch.setOnCheckedChangeListener((b, checked) -> {
            repo.setHapticsEnabled(checked);
            haptics.setEnabled(checked);
        });

        cueVol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                if (fromUser) {
                    repo.setCueVolume(p / 100f);
                    applyLiveAudio();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        ambVol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                if (fromUser) {
                    repo.setAmbientVolume(p / 100f);
                    applyLiveAudio();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        sheet.setContentView(sv);
        sheet.show();
    }

    private void applyLiveAudio() {
        synth.setConfig(activeCue, activeAmbient, repo.getCueVolume(), repo.getAmbientVolume());
        if (voiceGuide != null) {
            voiceGuide.setEnabled(activeCue == CueMode.VOICE_GUIDE);
            voiceGuide.setGender(activeGender);
            voiceGuide.setVolume(repo.getCueVolume());
        }
        updateAudioSummary();
    }

    private void promptScoreDialog(boolean isPre, ScoreCallback cb) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        row.setPadding(pad, pad, pad, pad);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(isPre ? R.string.checkin_pre_title : R.string.checkin_post_title)
                .setMessage(isPre ? R.string.checkin_pre_msg : R.string.checkin_post_msg)
                .setView(row)
                .setCancelable(false)
                .setNegativeButton(R.string.skip, (d, w) -> cb.onChosen(0))
                .create();

        for (int i = 1; i <= 5; i++) {
            final int score = i;
            Button b = new Button(requireContext());
            b.setText(String.valueOf(i));
            b.setTextColor(0xFFFFFFFF);
            b.setBackgroundResource(R.drawable.bg_card_oled);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(6, 0, 6, 0);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                if (isPre) preScore = score;
                dialog.dismiss();
                cb.onChosen(score);
            });
            row.addView(b);
        }
        dialog.show();
    }

    private void promptScoreDialog(boolean isPre, Runnable after) {
        promptScoreDialog(isPre, s -> after.run());
    }

    private String phaseLabel(BreathPhase p) {
        switch (p) {
            case PREPARE: return getString(R.string.phase_prepare);
            case INHALE: return getString(R.string.phase_inhale);
            case INHALE_TOP_UP: return getString(R.string.phase_top_up);
            case HOLD_FULL: return getString(R.string.phase_hold_full);
            case EXHALE: return getString(R.string.phase_exhale);
            case HOLD_EMPTY: return getString(R.string.phase_hold_empty);
            default: return getString(R.string.phase_ready);
        }
    }

    private String formatClock(int totalSec) {
        int m = Math.max(0, totalSec) / 60;
        int s = Math.max(0, totalSec) % 60;
        return String.format(Locale.US, "%d:%02d", m, s);
    }

    private void cleanupSession() {
        if (engine != null) engine.stop();
        if (synth != null) synth.stop();
        if (voiceGuide != null) { voiceGuide.shutdown(); voiceGuide = null; }
        if (haptics != null) haptics.cancel();
        stopAudioService();
        if (getActivity() != null) {
            requireActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            if (originalBrightness >= 0f || nightMode) {
                WindowManager.LayoutParams lp = requireActivity().getWindow().getAttributes();
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
                requireActivity().getWindow().setAttributes(lp);
            }
        }
    }

    @Override
    public void onDestroyView() {
        cleanupSession();
        super.onDestroyView();
    }

    private interface ScoreCallback { void onChosen(int score); }
}
