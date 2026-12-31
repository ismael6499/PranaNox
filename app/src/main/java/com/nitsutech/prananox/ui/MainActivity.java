package com.nitsutech.prananox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.model.BreathTechnique;
import com.nitsutech.prananox.model.BreathTechnique.TimingPreset;

import java.util.ArrayDeque;
import java.util.Deque;

public class MainActivity extends AppCompatActivity {
    public static final String ACTION_QUICK_REDIRECT = "com.nitsutech.prananox.ACTION_QUICK_REDIRECT";
    public static final String ACTION_DEEP_SLEEP = "com.nitsutech.prananox.ACTION_DEEP_SLEEP";

    private BottomNavigationView bottomNav;
    private PranaRepository repo;
    private final Deque<Integer> tabHistory = new ArrayDeque<>();
    private int currentTabId = R.id.nav_home;
    private boolean inSession = false;
    private boolean unlockedThisSession = false;
    private boolean lockDialogShowing = false;
    private boolean handlingBack = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        repo = PranaRepository.getInstance(this);

        bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (inSession) return false;
            if (id != currentTabId) {
                if (!handlingBack) {
                    tabHistory.push(currentTabId);
                }
                showTab(id);
            }
            return true;
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (inSession) {
                    Fragment f = getSupportFragmentManager().findFragmentByTag("session");
                    if (f instanceof SessionFragment) {
                        ((SessionFragment) f).requestExitWithConfirm();
                        return;
                    }
                    closeSession();
                    return;
                }
                Fragment cur = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
                if (cur instanceof LibraryFragment && ((LibraryFragment) cur).handleBackIfFiltered()) {
                    return;
                }
                if (!tabHistory.isEmpty()) {
                    int prev = tabHistory.pop();
                    handlingBack = true;
                    bottomNav.setSelectedItemId(prev);
                    handlingBack = false;
                    return;
                }
                if (currentTabId != R.id.nav_home) {
                    handlingBack = true;
                    bottomNav.setSelectedItemId(R.id.nav_home);
                    handlingBack = false;
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }
        });

        if (savedInstanceState == null) {
            showTab(R.id.nav_home);
            handleLaunchAction(getIntent());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (repo.isPinEnabled() && !unlockedThisSession && !lockDialogShowing) {
            lockDialogShowing = true;
            new LockGateDialog(this, repo, () -> {
                unlockedThisSession = true;
                lockDialogShowing = false;
            }).show();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleLaunchAction(intent);
    }

    private void handleLaunchAction(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (ACTION_QUICK_REDIRECT.equals(action)) {
            bottomNav.post(this::openRescueMode);
            intent.setAction(null);
        } else if (ACTION_DEEP_SLEEP.equals(action)) {
            bottomNav.post(() -> startFlow(TechniqueCatalog.FLOW_DEEP_SLEEP));
            intent.setAction(null);
        }
    }

    public void showTab(int tabId) {
        currentTabId = tabId;
        inSession = false;
        bottomNav.setVisibility(View.VISIBLE);
        Fragment f;
        if (tabId == R.id.nav_library) {
            f = new LibraryFragment();
        } else if (tabId == R.id.nav_progress) {
            f = new ProgressFragment();
        } else if (tabId == R.id.nav_settings) {
            f = new SettingsFragment();
        } else {
            f = new HomeFragment();
        }
        getSupportFragmentManager()
                .beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, f, "tab_" + tabId)
                .commit();
    }

    public void navigateToTab(int tabId) {
        if (tabId == currentTabId && !inSession) return;
        if (inSession) closeSession();
        bottomNav.setSelectedItemId(tabId);
    }

    public void openTechniqueDetail(String techId) {
        TechniqueDetailSheet.newInstance(techId)
                .show(getSupportFragmentManager(), "tech_detail");
    }

    public void openPinnedManager() {
        new PinnedManageSheet().show(getSupportFragmentManager(), "pinned_manage");
    }

    public void openIntentionGuide(String intentionId) {
        IntentionGuideSheet.newInstance(intentionId)
                .show(getSupportFragmentManager(), "intention_guide");
    }

    public void startTechnique(BreathTechnique tech, TimingPreset preset) {
        inSession = true;
        bottomNav.setVisibility(View.GONE);
        SessionFragment sf = SessionFragment.forTechnique(tech.id, preset);
        getSupportFragmentManager()
                .beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, sf, "session")
                .commit();
    }

    public void startTechniqueDefault(String techId) {
        BreathTechnique tech = TechniqueCatalog.getTechnique(techId);
        if (tech == null) return;
        startTechnique(tech, repo.getEffectiveTiming(tech));
    }

    public void openRescueMode() {
        inSession = true;
        bottomNav.setVisibility(View.GONE);
        getSupportFragmentManager()
                .beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, RescueFragment.newInstance(RescueFragment.STAGE_INTERRUPT), "rescue")
                .commit();
    }

    public void startRescueBreath() {
        inSession = true;
        bottomNav.setVisibility(View.GONE);
        getSupportFragmentManager()
                .beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, SessionFragment.forFlow(TechniqueCatalog.FLOW_QUICK_REDIRECT, true), "session")
                .commit();
    }

    public void openRescueComplete() {
        inSession = true;
        bottomNav.setVisibility(View.GONE);
        getSupportFragmentManager()
                .beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, RescueFragment.newInstance(RescueFragment.STAGE_COMPLETE), "rescue")
                .commit();
    }

    public void startFlow(String flowId) {
        inSession = true;
        bottomNav.setVisibility(View.GONE);
        SessionFragment sf = SessionFragment.forFlow(flowId);
        getSupportFragmentManager()
                .beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, sf, "session")
                .commit();
    }

    public void closeSession() {
        inSession = false;
        showTab(currentTabId);
    }
}
