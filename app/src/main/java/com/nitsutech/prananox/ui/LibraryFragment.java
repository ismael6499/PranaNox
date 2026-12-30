package com.nitsutech.prananox.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.ChipGroup;
import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.model.BreathCategory;
import com.nitsutech.prananox.model.BreathTechnique;
import com.nitsutech.prananox.model.FlowSequence;

import java.util.List;
import java.util.Locale;

public class LibraryFragment extends Fragment {
    private PranaRepository repo;
    private EditText searchInput;
    private ChipGroup chipGroup;
    private LinearLayout listContainer;
    private BreathCategory activeFilter = null; // null = ALL
    private String searchQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_library, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = PranaRepository.getInstance(requireContext());
        searchInput = view.findViewById(R.id.library_search);
        chipGroup = view.findViewById(R.id.library_chips);
        listContainer = view.findViewById(R.id.library_list_container);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT);
                rebuildList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                activeFilter = null;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chip_transmute) activeFilter = BreathCategory.TRANSMUTATION;
                else if (id == R.id.chip_coherence) activeFilter = BreathCategory.COHERENCE;
                else if (id == R.id.chip_sleep) activeFilter = BreathCategory.SLEEP;
                else if (id == R.id.chip_redirect) activeFilter = BreathCategory.REDIRECT;
                else activeFilter = null;
            }
            rebuildList();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        rebuildList();
    }

    public boolean handleBackIfFiltered() {
        if (!searchQuery.isEmpty() || activeFilter != null) {
            searchQuery = "";
            searchInput.setText("");
            activeFilter = null;
            chipGroup.check(R.id.chip_all);
            rebuildList();
            return true;
        }
        return false;
    }

    public void rebuildList() {
        if (!isAdded() || repo == null) return;
        listContainer.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(requireContext());

        List<String> pinned = repo.getPinnedIds();
        // Pinned items shown first (WhatsApp-style) when viewing all with no query
        if (activeFilter == null && searchQuery.isEmpty() && !pinned.isEmpty()) {
            addSectionLabel(getString(R.string.pinned_section_title));
            for (String pid : pinned) {
                if (TechniqueCatalog.isFlowId(pid)) {
                    FlowSequence f = TechniqueCatalog.getFlow(pid);
                    if (f != null) addFlowRow(inf, f);
                } else {
                    BreathTechnique t = TechniqueCatalog.getTechnique(pid);
                    if (t != null) addTechRow(inf, t);
                }
            }
            addSectionLabel(getString(R.string.all_techniques_section));
        }

        int shown = 0;
        for (BreathTechnique t : TechniqueCatalog.getTechniques()) {
            if (activeFilter != null && t.category != activeFilter) continue;
            if (!matchesQuery(getString(t.titleRes), getString(t.subtitleRes))) continue;
            addTechRow(inf, t);
            shown++;
        }
        for (FlowSequence f : TechniqueCatalog.getFlows()) {
            if (activeFilter != null && f.category != activeFilter) continue;
            if (!matchesQuery(getString(f.titleRes), getString(f.subtitleRes))) continue;
            addFlowRow(inf, f);
            shown++;
        }

        if (shown == 0) {
            TextView empty = new TextView(requireContext());
            empty.setText(R.string.library_no_results);
            empty.setTextColor(0xFF8C92A4);
            empty.setPadding(0, dp(32), 0, dp(32));
            empty.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            listContainer.addView(empty);
        }
    }

    private boolean matchesQuery(String title, String sub) {
        if (searchQuery.isEmpty()) return true;
        return title.toLowerCase(Locale.ROOT).contains(searchQuery)
                || sub.toLowerCase(Locale.ROOT).contains(searchQuery);
    }

    private void addSectionLabel(String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextColor(0xFF8C92A4);
        tv.setTextSize(12f);
        tv.setAllCaps(true);
        tv.setLetterSpacing(0.08f);
        tv.setPadding(dp(4), dp(14), dp(4), dp(6));
        listContainer.addView(tv);
    }

    private void addTechRow(LayoutInflater inf, BreathTechnique t) {
        View row = inf.inflate(R.layout.item_technique_row, listContainer, false);
        ImageView icon = row.findViewById(R.id.tech_icon);
        TextView title = row.findViewById(R.id.tech_title);
        TextView sub = row.findViewById(R.id.tech_sub);
        TextView badge = row.findViewById(R.id.tech_badge);
        ImageView pinBtn = row.findViewById(R.id.tech_pin_btn);

        icon.setImageResource(t.iconRes);
        icon.setImageTintList(ColorStateList.valueOf(t.category.accentColor));
        title.setText(t.titleRes);
        sub.setText(t.subtitleRes);
        badge.setText(repo.getEffectiveTiming(t).ratioLabel());
        badge.setTextColor(t.category.accentColor);

        updatePinIcon(pinBtn, repo.isPinned(t.id));
        pinBtn.setOnClickListener(v -> {
            PranaRepository.PinResult res = repo.togglePin(t.id);
            if (res == PranaRepository.PinResult.LIMIT_REACHED) {
                Toast.makeText(requireContext(), R.string.pinned_limit_msg, Toast.LENGTH_SHORT).show();
            } else {
                rebuildList();
            }
        });

        row.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openTechniqueDetail(t.id);
            }
        });
        listContainer.addView(row);
    }

    private void addFlowRow(LayoutInflater inf, FlowSequence f) {
        View row = inf.inflate(R.layout.item_technique_row, listContainer, false);
        ImageView icon = row.findViewById(R.id.tech_icon);
        TextView title = row.findViewById(R.id.tech_title);
        TextView sub = row.findViewById(R.id.tech_sub);
        TextView badge = row.findViewById(R.id.tech_badge);
        ImageView pinBtn = row.findViewById(R.id.tech_pin_btn);

        icon.setImageResource(f.iconRes);
        icon.setImageTintList(ColorStateList.valueOf(f.category.accentColor));
        title.setText(f.titleRes);
        sub.setText(f.subtitleRes);
        badge.setText(getString(R.string.flow_badge_fmt, Math.max(1, f.totalDurationSec() / 60)));
        badge.setTextColor(f.category.accentColor);

        updatePinIcon(pinBtn, repo.isPinned(f.id));
        pinBtn.setOnClickListener(v -> {
            PranaRepository.PinResult res = repo.togglePin(f.id);
            if (res == PranaRepository.PinResult.LIMIT_REACHED) {
                Toast.makeText(requireContext(), R.string.pinned_limit_msg, Toast.LENGTH_SHORT).show();
            } else {
                rebuildList();
            }
        });

        row.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).startFlow(f.id);
            }
        });
        listContainer.addView(row);
    }

    private void updatePinIcon(ImageView iv, boolean pinned) {
        iv.setImageResource(pinned ? R.drawable.ic_pin_filled : R.drawable.ic_pin_outline);
        iv.setImageTintList(ColorStateList.valueOf(pinned ? 0xFFF5A623 : 0xFF6B7285));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
