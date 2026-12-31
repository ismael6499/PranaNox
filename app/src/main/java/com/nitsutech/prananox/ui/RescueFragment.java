package com.nitsutech.prananox.ui;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;

import java.util.Locale;

/**
 * 3-step Urge Rescue Mode:
 * - Step 1: Fast physical pattern interrupt (squats prioritized + shuffle actions)
 * - Step 2: 2-minute guided transmutation breath (SessionFragment w/ FLOW_QUICK_REDIRECT)
 * - Step 3: Live protected streak, personal "My Why", 10-min cool-down timer, trigger log, victory counter
 */
public class RescueFragment extends Fragment {
    private static final String ARG_STAGE = "arg_stage";
    public static final int STAGE_INTERRUPT = 1;
    public static final int STAGE_COMPLETE = 3;

    private static final int[] ACTION_TITLES = new int[]{
            R.string.rescue_act_squats_title,
            R.string.rescue_act_cold_title,
            R.string.rescue_act_water_title,
            R.string.rescue_act_walk_title,
            R.string.rescue_act_stretch_title,
            R.string.rescue_act_write_title
    };
    private static final int[] ACTION_DESCS = new int[]{
            R.string.rescue_act_squats_desc,
            R.string.rescue_act_cold_desc,
            R.string.rescue_act_water_desc,
            R.string.rescue_act_walk_desc,
            R.string.rescue_act_stretch_desc,
            R.string.rescue_act_write_desc
    };

    private static final String[] TRIGGER_KEYS = new String[]{
            "stress", "boredom", "fatigue", "late_night", "social_media", "loneliness", "other"
    };
    private static final int[] TRIGGER_LABELS = new int[]{
            R.string.trig_stress, R.string.trig_boredom, R.string.trig_fatigue,
            R.string.trig_late_night, R.string.trig_social, R.string.trig_loneliness, R.string.trig_other
    };

    private PranaRepository repo;
    private int actionIndex = 0;
    private CountDownTimer coolDownTimer;
    private long coolDownRemainingMs = 10L * 60L * 1000L;
    private boolean coolDownRunning = false;
    private String selectedTrigger = "stress";

    private TextView actionTitle, actionDesc, cooldownClock, myWhyText;
    private Button cooldownToggleBtn;

    public static RescueFragment newInstance(int stage) {
        RescueFragment f = new RescueFragment();
        Bundle b = new Bundle();
        b.putInt(ARG_STAGE, stage);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_rescue, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = PranaRepository.getInstance(requireContext());
        int stage = getArguments() != null ? getArguments().getInt(ARG_STAGE, STAGE_INTERRUPT) : STAGE_INTERRUPT;

        LinearLayout stage1 = view.findViewById(R.id.rescue_stage_1);
        LinearLayout stage3 = view.findViewById(R.id.rescue_stage_3);
        TextView subtitle = view.findViewById(R.id.rescue_subtitle);

        view.findViewById(R.id.btn_rescue_close).setOnClickListener(v -> {
            stopCoolDown();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).closeSession();
            }
        });

        if (stage == STAGE_COMPLETE) {
            stage1.setVisibility(View.GONE);
            stage3.setVisibility(View.VISIBLE);
            subtitle.setText(R.string.rescue_stage3_sub);
            setupStage3(view);
        } else {
            stage1.setVisibility(View.VISIBLE);
            stage3.setVisibility(View.GONE);
            subtitle.setText(R.string.rescue_stage1_sub);
            setupStage1(view);
        }
    }

    private void setupStage1(View view) {
        actionTitle = view.findViewById(R.id.rescue_action_title);
        actionDesc = view.findViewById(R.id.rescue_action_desc);
        showAction(0);

        view.findViewById(R.id.btn_rescue_shuffle).setOnClickListener(v -> {
            actionIndex = (actionIndex + 1) % ACTION_TITLES.length;
            showAction(actionIndex);
        });

        view.findViewById(R.id.btn_rescue_next_breath).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).startRescueBreath();
            }
        });

        view.findViewById(R.id.btn_rescue_skip_to_timer).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openRescueComplete();
            }
        });
    }

    private void showAction(int idx) {
        actionTitle.setText(ACTION_TITLES[idx]);
        actionDesc.setText(ACTION_DESCS[idx]);
    }

    private void setupStage3(View view) {
        TextView streakView = view.findViewById(R.id.rescue_protected_streak);
        myWhyText = view.findViewById(R.id.rescue_my_why_text);
        cooldownClock = view.findViewById(R.id.rescue_cooldown_clock);
        cooldownToggleBtn = view.findViewById(R.id.btn_cooldown_toggle);
        ChipGroup triggerChips = view.findViewById(R.id.rescue_trigger_chips);

        int days = repo.getCurrentRetentionDays();
        long ms = repo.getCurrentRetentionElapsedMs();
        long hrs = (ms / (1000L * 60L * 60L)) % 24L;
        long mins = (ms / (1000L * 60L)) % 60L;
        streakView.setText(getString(R.string.rescue_streak_protected_fmt, days, hrs, mins));

        refreshMyWhy();
        view.findViewById(R.id.btn_edit_my_why).setOnClickListener(v -> editMyWhyDialog());

        updateClockLabel();
        cooldownToggleBtn.setOnClickListener(v -> {
            if (coolDownRunning) stopCoolDown();
            else startCoolDown();
        });
        view.findViewById(R.id.btn_cooldown_reset).setOnClickListener(v -> {
            stopCoolDown();
            coolDownRemainingMs = 10L * 60L * 1000L;
            updateClockLabel();
        });

        triggerChips.removeAllViews();
        for (int i = 0; i < TRIGGER_KEYS.length; i++) {
            final String key = TRIGGER_KEYS[i];
            Chip chip = new Chip(requireContext());
            chip.setText(TRIGGER_LABELS[i]);
            chip.setCheckable(true);
            chip.setChecked(i == 0);
            chip.setTextColor(0xFFEAEAEA);
            chip.setChipBackgroundColorResource(R.color.oled_surface_alt);
            chip.setOnCheckedChangeListener((btn, checked) -> {
                if (checked) selectedTrigger = key;
            });
            triggerChips.addView(chip);
        }

        view.findViewById(R.id.btn_urge_victory).setOnClickListener(v -> {
            stopCoolDown();
            repo.addUrgeVictory(selectedTrigger);
            int total = repo.getUrgeVictoryCount();
            Toast.makeText(requireContext(),
                    getString(R.string.rescue_victory_toast_fmt, total),
                    Toast.LENGTH_LONG).show();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).closeSession();
            }
        });
    }

    private void refreshMyWhy() {
        String why = repo.getMyWhy();
        if (why.isEmpty()) {
            myWhyText.setText(R.string.my_why_empty);
            myWhyText.setTextColor(0xFF8C92A4);
        } else {
            myWhyText.setText(why);
            myWhyText.setTextColor(0xFFF2F4F8);
        }
    }

    private void editMyWhyDialog() {
        EditText input = new EditText(requireContext());
        input.setText(repo.getMyWhy());
        input.setHint(R.string.my_why_hint);
        input.setMinLines(2);
        input.setMaxLines(4);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.my_why_title)
                .setView(input)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (d, w) -> {
                    repo.setMyWhy(input.getText().toString());
                    refreshMyWhy();
                })
                .show();
    }

    private void startCoolDown() {
        if (coolDownRemainingMs <= 0L) coolDownRemainingMs = 10L * 60L * 1000L;
        coolDownRunning = true;
        cooldownToggleBtn.setText(R.string.pause);
        coolDownTimer = new CountDownTimer(coolDownRemainingMs, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                coolDownRemainingMs = millisUntilFinished;
                if (isAdded()) updateClockLabel();
            }

            @Override
            public void onFinish() {
                coolDownRemainingMs = 0L;
                coolDownRunning = false;
                if (isAdded()) {
                    updateClockLabel();
                    cooldownToggleBtn.setText(R.string.start);
                    Toast.makeText(requireContext(), R.string.rescue_cooldown_done, Toast.LENGTH_SHORT).show();
                }
            }
        }.start();
    }

    private void stopCoolDown() {
        coolDownRunning = false;
        if (coolDownTimer != null) {
            coolDownTimer.cancel();
            coolDownTimer = null;
        }
        if (cooldownToggleBtn != null) cooldownToggleBtn.setText(R.string.start);
    }

    private void updateClockLabel() {
        long totalSec = coolDownRemainingMs / 1000L;
        long m = totalSec / 60L;
        long s = totalSec % 60L;
        cooldownClock.setText(String.format(Locale.US, "%02d:%02d", m, s));
    }

    @Override
    public void onDestroyView() {
        stopCoolDown();
        super.onDestroyView();
    }
}
