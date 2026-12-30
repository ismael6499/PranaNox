package com.nitsutech.prananox.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.model.BreathLevel;
import com.nitsutech.prananox.model.BreathTechnique;
import com.nitsutech.prananox.model.BreathTechnique.TimingPreset;

import java.util.Locale;

public class TechniqueDetailSheet extends BottomSheetDialogFragment {
    private static final String ARG_ID = "tech_id";

    private PranaRepository repo;
    private BreathTechnique tech;
    private float inSec, topSec, hfSec, exSec, heSec;
    private int rounds;

    private TextView inVal, hfVal, exVal, heVal, roundVal, estDurText;

    public static TechniqueDetailSheet newInstance(String techId) {
        TechniqueDetailSheet s = new TechniqueDetailSheet();
        Bundle b = new Bundle();
        b.putString(ARG_ID, techId);
        s.setArguments(b);
        return s;
    }

    @Override
    public int getTheme() {
        return R.style.Theme_PranaNox_Sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_technique_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = PranaRepository.getInstance(requireContext());
        String id = requireArguments().getString(ARG_ID, TechniqueCatalog.TECH_BOX);
        tech = TechniqueCatalog.getTechnique(id);
        if (tech == null) {
            dismiss();
            return;
        }

        TextView title = view.findViewById(R.id.detail_title);
        TextView purpose = view.findViewById(R.id.detail_purpose);
        TextView when = view.findViewById(R.id.detail_when);
        TextView posture = view.findViewById(R.id.detail_posture);
        TextView tip = view.findViewById(R.id.detail_tip);
        TextView safety = view.findViewById(R.id.detail_safety);
        ImageButton pinBtn = view.findViewById(R.id.detail_pin_btn);
        MaterialButtonToggleGroup levelGroup = view.findViewById(R.id.detail_level_group);
        MaterialButton startBtn = view.findViewById(R.id.detail_start_btn);

        inVal = view.findViewById(R.id.step_in_val);
        hfVal = view.findViewById(R.id.step_hf_val);
        exVal = view.findViewById(R.id.step_ex_val);
        heVal = view.findViewById(R.id.step_he_val);
        roundVal = view.findViewById(R.id.step_round_val);
        estDurText = view.findViewById(R.id.detail_est_duration);

        title.setText(tech.titleRes);
        purpose.setText(tech.purposeRes);
        when.setText(tech.whenToUseRes);
        posture.setText(tech.postureRes);
        tip.setText(tech.bandhaTipRes);
        safety.setText(tech.safetyRes);
        startBtn.setBackgroundTintList(ColorStateList.valueOf(tech.category.accentColor));

        updatePinBtn(pinBtn, repo.isPinned(tech.id));
        pinBtn.setOnClickListener(v -> {
            PranaRepository.PinResult res = repo.togglePin(tech.id);
            if (res == PranaRepository.PinResult.LIMIT_REACHED) {
                Toast.makeText(requireContext(), R.string.pinned_limit_msg, Toast.LENGTH_SHORT).show();
            } else {
                updatePinBtn(pinBtn, res == PranaRepository.PinResult.PINNED);
                refreshParentScreens();
            }
        });

        TimingPreset cur = repo.getEffectiveTiming(tech);
        loadTiming(cur);

        BreathLevel curLvl = repo.getLevelForTech(tech.id);
        if (curLvl == BreathLevel.INTERMEDIATE) levelGroup.check(R.id.lvl_inter);
        else if (curLvl == BreathLevel.ADVANCED) levelGroup.check(R.id.lvl_adv);
        else levelGroup.check(R.id.lvl_beg);

        levelGroup.addOnButtonCheckedListener((g, checkedId, isChecked) -> {
            if (!isChecked) return;
            BreathLevel lvl = BreathLevel.BEGINNER;
            if (checkedId == R.id.lvl_inter) lvl = BreathLevel.INTERMEDIATE;
            else if (checkedId == R.id.lvl_adv) lvl = BreathLevel.ADVANCED;
            repo.setLevelForTech(tech.id, lvl);
            loadTiming(tech.getPreset(lvl));
        });

        view.findViewById(R.id.step_in_minus).setOnClickListener(v -> { inSec = Math.max(1f, inSec - 0.5f); updateTimingViews(); });
        view.findViewById(R.id.step_in_plus).setOnClickListener(v -> { inSec = Math.min(20f, inSec + 0.5f); updateTimingViews(); });
        view.findViewById(R.id.step_hf_minus).setOnClickListener(v -> { hfSec = Math.max(0f, hfSec - 1f); updateTimingViews(); });
        view.findViewById(R.id.step_hf_plus).setOnClickListener(v -> { hfSec = Math.min(40f, hfSec + 1f); updateTimingViews(); });
        view.findViewById(R.id.step_ex_minus).setOnClickListener(v -> { exSec = Math.max(1f, exSec - 0.5f); updateTimingViews(); });
        view.findViewById(R.id.step_ex_plus).setOnClickListener(v -> { exSec = Math.min(30f, exSec + 0.5f); updateTimingViews(); });
        view.findViewById(R.id.step_he_minus).setOnClickListener(v -> { heSec = Math.max(0f, heSec - 1f); updateTimingViews(); });
        view.findViewById(R.id.step_he_plus).setOnClickListener(v -> { heSec = Math.min(20f, heSec + 1f); updateTimingViews(); });
        view.findViewById(R.id.step_round_minus).setOnClickListener(v -> { rounds = Math.max(1, rounds - 1); updateTimingViews(); });
        view.findViewById(R.id.step_round_plus).setOnClickListener(v -> { rounds = Math.min(240, rounds + 1); updateTimingViews(); });

        startBtn.setOnClickListener(v -> {
            TimingPreset preset = new TimingPreset(inSec, topSec, hfSec, exSec, heSec, rounds);
            repo.saveCustomTiming(tech.id, preset);
            dismiss();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).startTechnique(tech, preset);
            }
        });
    }

    private void loadTiming(TimingPreset p) {
        inSec = p.inhaleSec;
        topSec = p.inhaleTopUpSec;
        hfSec = p.holdFullSec;
        exSec = p.exhaleSec;
        heSec = p.holdEmptySec;
        rounds = p.defaultRounds;
        updateTimingViews();
    }

    private void updateTimingViews() {
        inVal.setText(fmt(inSec) + "s");
        hfVal.setText(fmt(hfSec) + "s");
        exVal.setText(fmt(exSec) + "s");
        heVal.setText(fmt(heSec) + "s");
        roundVal.setText(String.valueOf(rounds));
        int totalSec = Math.round((inSec + topSec + hfSec + exSec + heSec) * rounds);
        int m = totalSec / 60;
        int s = totalSec % 60;
        estDurText.setText(getString(R.string.est_duration_fmt, String.format(Locale.US, "%d:%02d", m, s)));
    }

    private String fmt(float v) {
        if (Math.abs(v - Math.round(v)) < 0.05f) return String.valueOf(Math.round(v));
        return String.format(Locale.US, "%.1f", v);
    }

    private void updatePinBtn(ImageButton btn, boolean pinned) {
        btn.setImageResource(pinned ? R.drawable.ic_pin_filled : R.drawable.ic_pin_outline);
        btn.setImageTintList(ColorStateList.valueOf(pinned ? 0xFFF5A623 : 0xFF8C92A4));
    }

    private void refreshParentScreens() {
        if (getActivity() == null) return;
        for (androidx.fragment.app.Fragment f : getActivity().getSupportFragmentManager().getFragments()) {
            if (f instanceof HomeFragment) ((HomeFragment) f).refreshDynamic();
            if (f instanceof LibraryFragment) ((LibraryFragment) f).rebuildList();
        }
    }
}
