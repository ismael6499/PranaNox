package com.nitsutech.prananox.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.model.FlowSequence;
import com.nitsutech.prananox.model.IntentionNeed;

public class IntentionGuideSheet extends BottomSheetDialogFragment {
    private static final String ARG_NEED = "need_id";

    public static IntentionGuideSheet newInstance(String needId) {
        IntentionGuideSheet s = new IntentionGuideSheet();
        Bundle b = new Bundle();
        b.putString(ARG_NEED, needId);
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
        return inflater.inflate(R.layout.sheet_intention_guide, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String id = requireArguments().getString(ARG_NEED, "");
        IntentionNeed need = null;
        for (IntentionNeed n : TechniqueCatalog.getIntentions()) {
            if (n.id.equals(id)) { need = n; break; }
        }
        if (need == null) { dismiss(); return; }

        ImageView icon = view.findViewById(R.id.guide_icon);
        TextView title = view.findViewById(R.id.guide_title);
        TextView why = view.findViewById(R.id.guide_why);
        TextView primaryTitle = view.findViewById(R.id.guide_primary_title);
        TextView primaryMeta = view.findViewById(R.id.guide_primary_meta);
        MaterialButton startPrimary = view.findViewById(R.id.guide_start_primary);
        TextView altTitle = view.findViewById(R.id.guide_alt_title);
        View altCard = view.findViewById(R.id.guide_alt_card);

        icon.setImageResource(need.iconRes);
        icon.setImageTintList(ColorStateList.valueOf(need.category.accentColor));
        title.setText(need.chipLabelRes);
        why.setText(need.whyRes);

        primaryTitle.setText(TechniqueCatalog.getTitleResForId(need.primaryItemId));
        if (need.primaryIsFlow) {
            FlowSequence f = TechniqueCatalog.getFlow(need.primaryItemId);
            primaryMeta.setText(getString(R.string.flow_badge_fmt, Math.max(1, f.totalDurationSec() / 60)));
        } else {
            primaryMeta.setText(R.string.guide_single_tech);
        }
        startPrimary.setBackgroundTintList(ColorStateList.valueOf(need.category.accentColor));

        final IntentionNeed finalNeed = need;
        startPrimary.setOnClickListener(v -> {
            dismiss();
            if (!(getActivity() instanceof MainActivity)) return;
            MainActivity act = (MainActivity) getActivity();
            if (finalNeed.primaryIsFlow) act.startFlow(finalNeed.primaryItemId);
            else act.startTechniqueDefault(finalNeed.primaryItemId);
        });

        altTitle.setText(TechniqueCatalog.getTitleResForId(need.altItemId));
        altCard.setOnClickListener(v -> {
            dismiss();
            if (!(getActivity() instanceof MainActivity)) return;
            MainActivity act = (MainActivity) getActivity();
            if (finalNeed.altIsFlow) act.startFlow(finalNeed.altItemId);
            else act.openTechniqueDetail(finalNeed.altItemId);
        });
    }
}
