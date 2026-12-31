package com.nitsutech.prananox.ui;

import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

import com.nitsutech.prananox.PranaNoxApp;
import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.model.AmbientMode;
import com.nitsutech.prananox.model.CueMode;
import com.nitsutech.prananox.model.VoiceGender;
import com.nitsutech.prananox.model.VoiceTimingMode;
import com.nitsutech.prananox.widget.PranaWidgetProvider;

public class SettingsFragment extends Fragment {
    private PranaRepository repo;
    private TextView cueValue;
    private TextView voiceGenderValue;
    private TextView voiceTimingValue;
    private TextView ambientValue;
    private TextView langValue;
    private TextView pinStatus;
    private SwitchCompat bioSwitch;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = PranaRepository.getInstance(requireContext());

        cueValue = view.findViewById(R.id.set_cue_value);
        voiceGenderValue = view.findViewById(R.id.set_voice_gender_value);
        voiceTimingValue = view.findViewById(R.id.set_voice_timing_value);
        ambientValue = view.findViewById(R.id.set_ambient_value);
        langValue = view.findViewById(R.id.set_lang_value);
        pinStatus = view.findViewById(R.id.set_pin_status);
        bioSwitch = view.findViewById(R.id.set_bio_switch);

        SeekBar cueVol = view.findViewById(R.id.set_cue_vol);
        cueVol.setProgress(Math.round(repo.getCueVolume() * 100f));
        cueVol.setOnSeekBarChangeListener(simpleSeek(p -> repo.setCueVolume(p / 100f)));

        SeekBar ambVol = view.findViewById(R.id.set_amb_vol);
        ambVol.setProgress(Math.round(repo.getAmbientVolume() * 100f));
        ambVol.setOnSeekBarChangeListener(simpleSeek(p -> repo.setAmbientVolume(p / 100f)));

        bindSwitch(view, R.id.set_haptics_switch, repo.isHapticsEnabled(), repo::setHapticsEnabled);
        bindSwitch(view, R.id.set_prepare_switch, repo.isPrepareEnabled(), repo::setPrepareEnabled);
        bindSwitch(view, R.id.set_bandha_switch, repo.isBandhaCueEnabled(), repo::setBandhaCueEnabled);
        bindSwitch(view, R.id.set_ramp_switch, repo.isRampUpEnabled(), repo::setRampUpEnabled);
        bindSwitch(view, R.id.set_night_switch, repo.isAutoNightSleep(), repo::setAutoNightSleep);
        bindSwitch(view, R.id.set_dim_switch, repo.isAutoDimSleep(), repo::setAutoDimSleep);
        bindSwitch(view, R.id.set_checkin_switch, repo.isCheckInPromptEnabled(), repo::setCheckInPromptEnabled);

        bioSwitch.setChecked(repo.isBiometricEnabled());
        bioSwitch.setOnCheckedChangeListener((btn, checked) -> {
            if (checked && !repo.isPinEnabled()) {
                btn.setChecked(false);
                Toast.makeText(requireContext(), R.string.pin_required_first, Toast.LENGTH_SHORT).show();
                return;
            }
            if (checked && !LockGateDialog.canUseBiometric(requireContext())) {
                btn.setChecked(false);
                Toast.makeText(requireContext(), R.string.biometric_unavailable, Toast.LENGTH_SHORT).show();
                return;
            }
            repo.setBiometricEnabled(checked);
        });

        view.findViewById(R.id.row_cue_mode).setOnClickListener(v -> pickCueMode());
        view.findViewById(R.id.row_voice_gender).setOnClickListener(v -> pickVoiceGender());
        view.findViewById(R.id.row_voice_timing).setOnClickListener(v -> pickVoiceTiming());
        view.findViewById(R.id.row_ambient_mode).setOnClickListener(v -> pickAmbientMode());
        view.findViewById(R.id.row_language).setOnClickListener(v -> pickLanguage());
        view.findViewById(R.id.row_pin).setOnClickListener(v -> configurePin());
        view.findViewById(R.id.row_clear_history).setOnClickListener(v -> confirmClearHistory());

        refreshLabels();
    }

    private void refreshLabels() {
        cueValue.setText(cueModeLabel(repo.getCueMode()));
        voiceGenderValue.setText(repo.getVoiceGender() == VoiceGender.MALE ? R.string.voice_male : R.string.voice_female);
        voiceTimingValue.setText(voiceTimingLabel(repo.getVoiceTimingMode()));
        ambientValue.setText(ambientModeLabel(repo.getAmbientMode()));
        String lang = repo.getLanguageMode();
        if ("en".equals(lang)) langValue.setText(R.string.lang_english);
        else if ("es".equals(lang)) langValue.setText(R.string.lang_spanish);
        else langValue.setText(R.string.lang_system);

        pinStatus.setText(repo.isPinEnabled() ? R.string.pin_enabled : R.string.pin_disabled);
        bioSwitch.setChecked(repo.isBiometricEnabled());
    }

    private void pickCueMode() {
        CueMode[] modes = CueMode.values();
        String[] labels = new String[modes.length];
        int checked = 0;
        for (int i = 0; i < modes.length; i++) {
            labels[i] = getString(cueModeLabel(modes[i]));
            if (modes[i] == repo.getCueMode()) checked = i;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.set_cue_mode_title)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    repo.setCueMode(modes[which]);
                    refreshLabels();
                    d.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void pickVoiceGender() {
        VoiceGender[] genders = VoiceGender.values();
        String[] labels = new String[]{getString(R.string.voice_female), getString(R.string.voice_male)};
        int checked = repo.getVoiceGender() == VoiceGender.MALE ? 1 : 0;
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.set_voice_gender_title)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    repo.setVoiceGender(genders[which]);
                    refreshLabels();
                    d.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void pickVoiceTiming() {
        VoiceTimingMode[] modes = VoiceTimingMode.values();
        String[] labels = new String[]{
                getString(R.string.vt_pre_cue),
                getString(R.string.vt_pause_gap),
                getString(R.string.vt_immediate)
        };
        int checked = repo.getVoiceTimingMode().ordinal();
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.set_voice_timing_title)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    repo.setVoiceTimingMode(modes[which]);
                    refreshLabels();
                    d.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    public static int voiceTimingLabel(VoiceTimingMode mode) {
        switch (mode) {
            case PAUSE_GAP: return R.string.vt_pause_gap_short;
            case IMMEDIATE: return R.string.vt_immediate_short;
            case PRE_CUE: default: return R.string.vt_pre_cue_short;
        }
    }

    private void pickAmbientMode() {
        AmbientMode[] modes = AmbientMode.values();
        String[] labels = new String[modes.length];
        int checked = 0;
        for (int i = 0; i < modes.length; i++) {
            labels[i] = getString(ambientModeLabel(modes[i]));
            if (modes[i] == repo.getAmbientMode()) checked = i;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.set_ambient_mode_title)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    repo.setAmbientMode(modes[which]);
                    refreshLabels();
                    d.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void pickLanguage() {
        String[] codes = new String[]{"system", "en", "es"};
        String[] labels = new String[]{
                getString(R.string.lang_system),
                getString(R.string.lang_english),
                getString(R.string.lang_spanish)
        };
        int checked = 0;
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(repo.getLanguageMode())) checked = i;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.set_lang_title)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    repo.setLanguageMode(codes[which]);
                    d.dismiss();
                    if (requireActivity().getApplication() instanceof PranaNoxApp) {
                        ((PranaNoxApp) requireActivity().getApplication()).applySavedLanguage();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void configurePin() {
        if (repo.isPinEnabled()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.set_pin_title)
                    .setItems(new String[]{
                            getString(R.string.pin_change),
                            getString(R.string.pin_disable)
                    }, (d, which) -> {
                        if (which == 0) promptNewPin();
                        else {
                            repo.setPin(null);
                            refreshLabels();
                            Toast.makeText(requireContext(), R.string.pin_disabled_toast, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } else {
            promptNewPin();
        }
    }

    private void promptNewPin() {
        EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        input.setHint(R.string.pin_hint);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.pin_set_title)
                .setView(input)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String p = input.getText().toString().trim();
                    if (p.length() != 4) {
                        Toast.makeText(requireContext(), R.string.pin_four_digits, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    repo.setPin(p);
                    refreshLabels();
                    Toast.makeText(requireContext(), R.string.pin_saved_toast, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.clear_history_title)
                .setMessage(R.string.clear_history_msg)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.clear_confirm, (d, w) -> {
                    repo.clearAllHistory();
                    PranaWidgetProvider.refreshAll(requireContext());
                    Toast.makeText(requireContext(), R.string.clear_done, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void bindSwitch(View root, int id, boolean init, BoolConsumer setter) {
        SwitchCompat sw = root.findViewById(id);
        sw.setChecked(init);
        sw.setOnCheckedChangeListener((b, c) -> setter.accept(c));
    }

    private SeekBar.OnSeekBarChangeListener simpleSeek(IntConsumer onChange) {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) onChange.accept(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        };
    }

    public static int cueModeLabel(CueMode mode) {
        switch (mode) {
            case VOICE_GUIDE: return R.string.cue_voice;
            case HARMONIC: return R.string.cue_harmonic;
            case BOWL: return R.string.cue_bowl;
            case BEEPS: return R.string.cue_beeps;
            case VIBRATE_ONLY: return R.string.cue_vibrate;
            case SILENT: default: return R.string.cue_silent;
        }
    }

    public static int ambientModeLabel(AmbientMode mode) {
        switch (mode) {
            case BINAURAL_PROGRESSIVE: return R.string.amb_binaural_prog;
            case BINAURAL_ALPHA: return R.string.amb_binaural_alpha;
            case BINAURAL_THETA: return R.string.amb_binaural_theta;
            case BINAURAL_DELTA: return R.string.amb_binaural_delta;
            case BROWN_NOISE: return R.string.amb_brown;
            case RAIN: return R.string.amb_rain;
            case NONE: default: return R.string.amb_none;
        }
    }

    private interface BoolConsumer { void accept(boolean v); }
    private interface IntConsumer { void accept(int v); }
}
