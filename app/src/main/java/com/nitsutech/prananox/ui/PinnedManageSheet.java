package com.nitsutech.prananox.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.model.BreathCategory;

import java.util.List;

/**
 * Reorder or unpin up to 5 top pinned favorites (WhatsApp-style).
 */
public class PinnedManageSheet extends BottomSheetDialogFragment {
    private PranaRepository repo;
    private LinearLayout listContainer;

    @Override
    public int getTheme() {
        return R.style.Theme_PranaNox_Sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_pinned_manage, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = PranaRepository.getInstance(requireContext());
        listContainer = view.findViewById(R.id.pinned_manage_list);
        view.findViewById(R.id.pinned_manage_done).setOnClickListener(v -> dismiss());
        rebuild();
    }

    private void rebuild() {
        listContainer.removeAllViews();
        List<String> ids = repo.getPinnedIds();
        if (ids.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText(R.string.pinned_empty_hint);
            tv.setTextColor(0xFF8C92A4);
            int pad = Math.round(16 * getResources().getDisplayMetrics().density);
            tv.setPadding(0, pad, 0, pad);
            listContainer.addView(tv);
            notifyParents();
            return;
        }
        LayoutInflater inf = LayoutInflater.from(requireContext());
        for (int i = 0; i < ids.size(); i++) {
            final int pos = i;
            final String id = ids.get(i);
            View row = inf.inflate(R.layout.item_pinned_manage_row, listContainer, false);
            ImageView icon = row.findViewById(R.id.pm_icon);
            TextView title = row.findViewById(R.id.pm_title);
            ImageButton up = row.findViewById(R.id.pm_up);
            ImageButton down = row.findViewById(R.id.pm_down);
            ImageButton remove = row.findViewById(R.id.pm_remove);

            BreathCategory cat = TechniqueCatalog.getCategoryForId(id);
            icon.setImageResource(TechniqueCatalog.getIconResForId(id));
            icon.setImageTintList(ColorStateList.valueOf(cat.accentColor));
            title.setText(TechniqueCatalog.getTitleResForId(id));

            up.setEnabled(pos > 0);
            up.setAlpha(pos > 0 ? 1f : 0.25f);
            up.setOnClickListener(v -> {
                repo.movePinned(pos, pos - 1);
                rebuild();
            });

            down.setEnabled(pos < ids.size() - 1);
            down.setAlpha(pos < ids.size() - 1 ? 1f : 0.25f);
            down.setOnClickListener(v -> {
                repo.movePinned(pos, pos + 1);
                rebuild();
            });

            remove.setOnClickListener(v -> {
                repo.togglePin(id);
                rebuild();
            });

            listContainer.addView(row);
        }
        notifyParents();
    }

    private void notifyParents() {
        if (getActivity() == null) return;
        for (androidx.fragment.app.Fragment f : getActivity().getSupportFragmentManager().getFragments()) {
            if (f instanceof HomeFragment) ((HomeFragment) f).refreshDynamic();
            if (f instanceof LibraryFragment) ((LibraryFragment) f).rebuildList();
        }
    }
}
