package com.nitsutech.prananox.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.data.TechniqueCatalog;
import com.nitsutech.prananox.model.DaySummary;
import com.nitsutech.prananox.model.RetentionReset;
import com.nitsutech.prananox.model.SessionRecord;
import com.nitsutech.prananox.ui.view.DualCalendarView;
import com.nitsutech.prananox.widget.PranaWidgetProvider;

import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProgressFragment extends Fragment {
    private static final int[] MILESTONES = new int[]{3, 7, 14, 21, 30, 60, 90, 180, 365};

    private PranaRepository repo;
    private TextView retDaysText;
    private TextView retBestText;
    private TextView retStartedAtText;
    private TextView milestoneLabel;
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || repo == null) return;
            updateRetentionClockLabels();
            clockHandler.postDelayed(this, 30000L);
        }
    };
    private ProgressBar milestoneBar;
    private TextView breathStreakText;
    private TextView totalMinText;
    private TextView breathDaysText;
    private TextView urgeCountText;
    private TextView urgeInsightText;
    private TextView monthLabel;
    private TextView dayDetailText;
    private DualCalendarView calendarView;
    private LinearLayout recentSessionsContainer;
    private LinearLayout resetsContainer;

    private int shownYear;
    private int shownMonth;
    private String selectedDayKey;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_progress, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = PranaRepository.getInstance(requireContext());

        retDaysText = view.findViewById(R.id.prog_ret_days);
        retBestText = view.findViewById(R.id.prog_ret_best);
        retStartedAtText = view.findViewById(R.id.prog_ret_started_at);
        milestoneLabel = view.findViewById(R.id.prog_milestone_label);
        milestoneBar = view.findViewById(R.id.prog_milestone_bar);
        breathStreakText = view.findViewById(R.id.prog_breath_streak);
        totalMinText = view.findViewById(R.id.prog_total_min);
        breathDaysText = view.findViewById(R.id.prog_breath_days);
        urgeCountText = view.findViewById(R.id.prog_urge_count);
        urgeInsightText = view.findViewById(R.id.prog_urge_insight);
        view.findViewById(R.id.btn_prog_open_rescue).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openRescueMode();
            }
        });
        monthLabel = view.findViewById(R.id.prog_month_label);
        dayDetailText = view.findViewById(R.id.prog_day_detail);
        calendarView = view.findViewById(R.id.prog_calendar);
        recentSessionsContainer = view.findViewById(R.id.prog_recent_sessions);
        resetsContainer = view.findViewById(R.id.prog_resets_container);

        Calendar now = Calendar.getInstance();
        shownYear = now.get(Calendar.YEAR);
        shownMonth = now.get(Calendar.MONTH);
        selectedDayKey = PranaRepository.dayKeyForMs(now.getTimeInMillis());

        String[] weekdays = new String[]{
                getString(R.string.wd_mon), getString(R.string.wd_tue), getString(R.string.wd_wed),
                getString(R.string.wd_thu), getString(R.string.wd_fri), getString(R.string.wd_sat),
                getString(R.string.wd_sun)
        };
        calendarView.setWeekdayLabels(weekdays);
        calendarView.setOnDaySelectedListener((dayKey, summary) -> {
            selectedDayKey = dayKey;
            showDayDetail(dayKey, summary);
        });

        view.findViewById(R.id.btn_prev_month).setOnClickListener(v -> {
            shownMonth--;
            if (shownMonth < 0) { shownMonth = 11; shownYear--; }
            refreshCalendar();
        });
        view.findViewById(R.id.btn_next_month).setOnClickListener(v -> {
            shownMonth++;
            if (shownMonth > 11) { shownMonth = 0; shownYear++; }
            refreshCalendar();
        });

        view.findViewById(R.id.btn_set_start_date).setOnClickListener(v -> openStartDatePicker());
        view.findViewById(R.id.btn_reset_retention).setOnClickListener(v -> openCompassionateResetDialog());
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshAll();
        clockHandler.removeCallbacks(clockTick);
        clockHandler.postDelayed(clockTick, 30000L);
    }

    @Override
    public void onPause() {
        clockHandler.removeCallbacks(clockTick);
        super.onPause();
    }

    private void updateRetentionClockLabels() {
        int retDays = repo.getCurrentRetentionDays();
        long elapsedMs = repo.getCurrentRetentionElapsedMs();
        long hours = (elapsedMs / (1000L * 60L * 60L)) % 24L;
        long mins = (elapsedMs / (1000L * 60L)) % 60L;
        SimpleDateFormat fmt = new SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault());
        String startStr = fmt.format(new Date(repo.getRetentionStartMs()));
        retDaysText.setText(String.valueOf(retDays));
        retStartedAtText.setText(getString(R.string.ret_started_at_fmt, hours, mins, startStr));
    }

    private void refreshAll() {
        if (!isAdded() || repo == null) return;
        int retDays = repo.getCurrentRetentionDays();
        int best = repo.getBestRetentionDays();
        updateRetentionClockLabels();
        retBestText.setText(getString(R.string.best_streak_fmt, best));

        int nextGoal = MILESTONES[MILESTONES.length - 1];
        for (int m : MILESTONES) {
            if (retDays < m) { nextGoal = m; break; }
        }
        milestoneLabel.setText(getString(R.string.milestone_progress_fmt, retDays, nextGoal));
        milestoneBar.setMax(nextGoal);
        milestoneBar.setProgress(Math.min(retDays, nextGoal));

        breathStreakText.setText(getString(R.string.days_count_fmt, repo.getBreathingStreakDays()));
        totalMinText.setText(getString(R.string.minutes_short_fmt, repo.getTotalBreathMinutes()));
        breathDaysText.setText(String.valueOf(repo.getDistinctBreathDays()));

        int victories = repo.getUrgeVictoryCount();
        urgeCountText.setText(String.valueOf(victories));
        if (victories == 0) {
            urgeInsightText.setText(R.string.urge_insight_empty);
        } else {
            String topTrig = repo.getTopUrgeTriggerKey();
            int peakHour = repo.getPeakUrgeHour();
            urgeInsightText.setText(getString(R.string.urge_insight_fmt,
                    getString(triggerLabelForKey(topTrig)), peakHour));
        }

        refreshCalendar();
        refreshRecentSessions();
        refreshResets();
    }

    private void refreshCalendar() {
        String monthName = new DateFormatSymbols(Locale.getDefault()).getMonths()[shownMonth];
        String cap = monthName.substring(0, 1).toUpperCase(Locale.getDefault()) + monthName.substring(1);
        monthLabel.setText(cap + " " + shownYear);

        Map<String, DaySummary> map = repo.buildMonthSummaries(shownYear, shownMonth);
        calendarView.setMonthData(shownYear, shownMonth, map, selectedDayKey);
        showDayDetail(selectedDayKey, map.get(selectedDayKey));
    }

    private void showDayDetail(String dayKey, DaySummary s) {
        if (s == null) {
            dayDetailText.setText(getString(R.string.day_detail_empty, dayKey));
            return;
        }
        String retState = s.hasRetention ? getString(R.string.day_ret_yes)
                : (s.hadReset ? getString(R.string.day_ret_reset) : getString(R.string.day_ret_none));
        int min = Math.round(s.breathSeconds / 60f);
        String breathState = s.breathSessions > 0
                ? getString(R.string.day_breath_fmt, s.breathSessions, min)
                : getString(R.string.day_breath_none);
        dayDetailText.setText(dayKey + "  •  " + retState + "  •  " + breathState);
    }

    private void openStartDatePicker() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(repo.getRetentionStartMs());
        DatePickerDialog dlg = new DatePickerDialog(
                requireContext(),
                (picker, y, m, d) -> {
                    TimePickerDialog tp = new TimePickerDialog(
                            requireContext(),
                            (timePicker, hour, minute) -> {
                                Calendar picked = Calendar.getInstance();
                                picked.set(y, m, d, hour, minute, 0);
                                picked.set(Calendar.MILLISECOND, 0);
                                repo.setRetentionStartDateMs(picked.getTimeInMillis());
                                PranaWidgetProvider.refreshAll(requireContext());
                                refreshAll();
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            true
                    );
                    tp.show();
                },
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        );
        dlg.getDatePicker().setMaxDate(System.currentTimeMillis());
        dlg.show();
    }

    private void openCompassionateResetDialog() {
        View dv = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_reset_retention, null);
        EditText noteInput = dv.findViewById(R.id.reset_note_input);
        String[] triggerKeys = new String[]{"stress", "boredom", "fatigue", "late_night", "social_media", "other"};
        String[] triggerLabels = new String[]{
                getString(R.string.trig_stress), getString(R.string.trig_boredom),
                getString(R.string.trig_fatigue), getString(R.string.trig_late_night),
                getString(R.string.trig_social), getString(R.string.trig_other)
        };
        final int[] chosen = new int[]{0};

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.reset_dialog_title)
                .setMessage(R.string.reset_dialog_message)
                .setSingleChoiceItems(triggerLabels, 0, (d, which) -> chosen[0] = which)
                .setView(dv)
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.reset_only_btn, (d, w) -> {
                    repo.resetRetentionStreak(triggerKeys[chosen[0]], noteInput.getText().toString().trim());
                    PranaWidgetProvider.refreshAll(requireContext());
                    Toast.makeText(requireContext(), R.string.reset_done_msg, Toast.LENGTH_SHORT).show();
                    refreshAll();
                })
                .setPositiveButton(R.string.reset_and_recover_btn, (d, w) -> {
                    repo.resetRetentionStreak(triggerKeys[chosen[0]], noteInput.getText().toString().trim());
                    PranaWidgetProvider.refreshAll(requireContext());
                    refreshAll();
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).startFlow(TechniqueCatalog.FLOW_QUICK_REDIRECT);
                    }
                })
                .create();
        dialog.show();
    }

    private void refreshRecentSessions() {
        recentSessionsContainer.removeAllViews();
        List<SessionRecord> list = repo.getSessions();
        if (list.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText(R.string.no_sessions_yet);
            tv.setTextColor(0xFF8C92A4);
            tv.setPadding(0, dp(8), 0, dp(8));
            recentSessionsContainer.addView(tv);
            return;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("MMM d, HH:mm", Locale.getDefault());
        LayoutInflater inf = LayoutInflater.from(requireContext());
        int count = Math.min(list.size(), 8);
        for (int i = 0; i < count; i++) {
            SessionRecord r = list.get(i);
            View row = inf.inflate(R.layout.item_history_row, recentSessionsContainer, false);
            TextView title = row.findViewById(R.id.hist_title);
            TextView sub = row.findViewById(R.id.hist_sub);
            TextView right = row.findViewById(R.id.hist_right);

            title.setText(TechniqueCatalog.getTitleResForId(r.itemId));
            String score = (r.preScore > 0 && r.postScore > 0)
                    ? "  •  " + r.preScore + " → " + r.postScore
                    : "";
            sub.setText(fmt.format(new Date(r.timestampMs)) + score);
            right.setText(getString(R.string.minutes_short_fmt, Math.max(1, Math.round(r.durationSec / 60f))));
            recentSessionsContainer.addView(row);
        }
    }

    private void refreshResets() {
        resetsContainer.removeAllViews();
        List<RetentionReset> resets = repo.getResets();
        if (resets.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText(R.string.no_resets_yet);
            tv.setTextColor(0xFF8C92A4);
            tv.setPadding(0, dp(8), 0, dp(8));
            resetsContainer.addView(tv);
            return;
        }
        LayoutInflater inf = LayoutInflater.from(requireContext());
        int count = Math.min(resets.size(), 5);
        for (int i = 0; i < count; i++) {
            RetentionReset rr = resets.get(i);
            View row = inf.inflate(R.layout.item_history_row, resetsContainer, false);
            TextView title = row.findViewById(R.id.hist_title);
            TextView sub = row.findViewById(R.id.hist_sub);
            TextView right = row.findViewById(R.id.hist_right);

            title.setText(triggerLabelForKey(rr.triggerKey));
            sub.setText(rr.dayKey + (rr.note.isEmpty() ? "" : "  •  " + rr.note));
            right.setText(getString(R.string.days_count_fmt, rr.streakBefore));
            right.setTextColor(0xFFE07A5F);
            resetsContainer.addView(row);
        }
    }

    private int triggerLabelForKey(String key) {
        switch (key) {
            case "stress": return R.string.trig_stress;
            case "boredom": return R.string.trig_boredom;
            case "fatigue": return R.string.trig_fatigue;
            case "late_night": return R.string.trig_late_night;
            case "social_media": return R.string.trig_social;
            case "loneliness": return R.string.trig_loneliness;
            default: return R.string.trig_other;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
