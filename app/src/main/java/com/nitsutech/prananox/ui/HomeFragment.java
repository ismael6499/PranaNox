package com.nitsutech.prananox.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.model.BreathCategory;
import com.nitsutech.prananox.model.BreathTechnique;
import com.nitsutech.prananox.model.FlowSequence;
import com.nitsutech.prananox.model.IntentionNeed;

import java.util.List;

public class HomeFragment extends Fragment {
    private PranaRepository repo;
    private TextView retDaysText;
    private TextView retElapsedText;
    private TextView breathStreakText;
    private TextView todayMinText;
    private LinearLayout pinnedContainer;
    private View pinnedEmpty;
    private LinearLayout intentionsContainer;
    private LinearLayout flowsContainer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = PranaRepository.getInstance(requireContext());

        retDaysText = view.findViewById(R.id.home_ret_days);
        retElapsedText = view.findViewById(R.id.home_ret_elapsed);
        breathStreakText = view.findViewById(R.id.home_breath_streak);
        todayMinText = view.findViewById(R.id.home_today_min);
        pinnedContainer = view.findViewById(R.id.home_pinned_container);
        pinnedEmpty = view.findViewById(R.id.home_pinned_empty);
        intentionsContainer = view.findViewById(R.id.home_intentions_container);
        flowsContainer = view.findViewById(R.id.home_flows_container);

        view.findViewById(R.id.home_streak_card).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_progress);
            }
        });

        view.findViewById(R.id.btn_quick_redirect).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).startFlow(TechniqueCatalog.FLOW_QUICK_REDIRECT);
            }
        });

        view.findViewById(R.id.btn_manage_pinned).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openPinnedManager();
            }
        });

        view.findViewById(R.id.btn_browse_all).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_library);
            }
        });

        buildIntentions();
        buildFlows();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshDynamic();
    }

    public void refreshDynamic() {
        if (!isAdded() || repo == null) return;
        int retDays = repo.getCurrentRetentionDays();
        long elapsedMs = repo.getCurrentRetentionElapsedMs();
        long hours = (elapsedMs / (1000L * 60L * 60L)) % 24L;
        long mins = (elapsedMs / (1000L * 60L)) % 60L;
        int bStreak = repo.getBreathingStreakDays();
        int todayMin = repo.getTodayBreathMinutes();

        retDaysText.setText(getString(R.string.days_count_fmt, retDays));
        retElapsedText.setText(getString(R.string.ret_elapsed_hm_fmt, hours, mins));
        breathStreakText.setText(getString(R.string.days_count_fmt, bStreak));
        todayMinText.setText(getString(R.string.today_minutes_fmt, todayMin));
        rebuildPinned();
    }

    private void rebuildPinned() {
        pinnedContainer.removeAllViews();
        List<String> pinned = repo.getPinnedIds();
        if (pinned.isEmpty()) {
            pinnedEmpty.setVisibility(View.VISIBLE);
            return;
        }
        pinnedEmpty.setVisibility(View.GONE);
        LayoutInflater inf = LayoutInflater.from(requireContext());
        for (String id : pinned) {
            View card = inf.inflate(R.layout.item_pinned_card, pinnedContainer, false);
            ImageView icon = card.findViewById(R.id.pinned_icon);
            TextView title = card.findViewById(R.id.pinned_title);
            TextView purpose = card.findViewById(R.id.pinned_purpose);
            TextView meta = card.findViewById(R.id.pinned_meta);
            View dot = card.findViewById(R.id.pinned_accent_bar);

            BreathCategory cat = TechniqueCatalog.getCategoryForId(id);
            dot.setBackgroundColor(cat.accentColor);
            icon.setImageResource(TechniqueCatalog.getIconResForId(id));
            icon.setImageTintList(ColorStateList.valueOf(cat.accentColor));
            title.setText(TechniqueCatalog.getTitleResForId(id));
            purpose.setTextColor(cat.accentColor);

            if (TechniqueCatalog.isFlowId(id)) {
                FlowSequence f = TechniqueCatalog.getFlow(id);
                purpose.setText(R.string.tag_guided_flow_short);
                meta.setText(getString(R.string.flow_badge_fmt, Math.max(1, f.totalDurationSec() / 60)));
            } else {
                BreathTechnique t = TechniqueCatalog.getTechnique(id);
                purpose.setText(t.bestForRes);
                meta.setText(repo.getEffectiveTiming(t).ratioLabel());
            }

            card.setOnClickListener(v -> {
                if (!(getActivity() instanceof MainActivity)) return;
                MainActivity act = (MainActivity) getActivity();
                if (TechniqueCatalog.isFlowId(id)) {
                    act.startFlow(id);
                } else {
                    act.startTechniqueDefault(id);
                }
            });

            card.setOnLongClickListener(v -> {
                if (!(getActivity() instanceof MainActivity)) return true;
                MainActivity act = (MainActivity) getActivity();
                if (TechniqueCatalog.isFlowId(id)) {
                    FlowSequence f = TechniqueCatalog.getFlow(id);
                    new AlertDialog.Builder(requireContext())
                            .setTitle(f.titleRes)
                            .setMessage(f.descriptionRes)
                            .setNeutralButton(R.string.manage_btn, (d, w) -> act.openPinnedManager())
                            .setNegativeButton(R.string.close, null)
                            .setPositiveButton(R.string.start_now, (d, w) -> act.startFlow(id))
                            .show();
                } else {
                    act.openTechniqueDetail(id);
                }
                return true;
            });

            pinnedContainer.addView(card);
        }
    }

    private void buildIntentions() {
        intentionsContainer.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(requireContext());
        List<IntentionNeed> needs = TechniqueCatalog.getIntentions();
        for (int i = 0; i < needs.size(); i += 2) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(8);
            row.setLayoutParams(rlp);

            row.addView(makeIntentionView(inf, row, needs.get(i), true));
            if (i + 1 < needs.size()) {
                row.addView(makeIntentionView(inf, row, needs.get(i + 1), false));
            }
            intentionsContainer.addView(row);
        }
    }

    private View makeIntentionView(LayoutInflater inf, ViewGroup parent, IntentionNeed need, boolean left) {
        View v = inf.inflate(R.layout.item_intention_tile, parent, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (left) lp.setMarginEnd(dp(4));
        else lp.setMarginStart(dp(4));
        v.setLayoutParams(lp);

        ImageView icon = v.findViewById(R.id.intention_icon);
        TextView label = v.findViewById(R.id.intention_label);
        icon.setImageResource(need.iconRes);
        icon.setImageTintList(ColorStateList.valueOf(need.category.accentColor));
        label.setText(need.chipLabelRes);

        v.setOnClickListener(click -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openIntentionGuide(need.id);
            }
        });
        return v;
    }

    private void buildFlows() {
        flowsContainer.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(requireContext());
        for (FlowSequence f : TechniqueCatalog.getFlows()) {
            View card = inf.inflate(R.layout.item_flow_card, flowsContainer, false);
            ImageView icon = card.findViewById(R.id.flow_icon);
            TextView title = card.findViewById(R.id.flow_title);
            TextView sub = card.findViewById(R.id.flow_sub);
            TextView dur = card.findViewById(R.id.flow_duration);
            ImageView pinBtn = card.findViewById(R.id.flow_pin_btn);

            icon.setImageResource(f.iconRes);
            icon.setImageTintList(ColorStateList.valueOf(f.category.accentColor));
            title.setText(f.titleRes);
            sub.setText(f.subtitleRes);
            dur.setText(getString(R.string.minutes_short_fmt, Math.max(1, f.totalDurationSec() / 60)));

            updatePinTint(pinBtn, repo.isPinned(f.id));
            pinBtn.setOnClickListener(v -> {
                PranaRepository.PinResult res = repo.togglePin(f.id);
                if (res == PranaRepository.PinResult.LIMIT_REACHED) {
                    Toast.makeText(requireContext(), R.string.pinned_limit_msg, Toast.LENGTH_SHORT).show();
                } else {
                    updatePinTint(pinBtn, res == PranaRepository.PinResult.PINNED);
                    rebuildPinned();
                }
            });

            card.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).startFlow(f.id);
                }
            });
            flowsContainer.addView(card);
        }
    }

    private void updatePinTint(ImageView iv, boolean pinned) {
        iv.setImageResource(pinned ? R.drawable.ic_pin_filled : R.drawable.ic_pin_outline);
        iv.setImageTintList(ColorStateList.valueOf(pinned ? 0xFFF5A623 : 0xFF6B7285));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
