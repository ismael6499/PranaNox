package com.nitsutech.prananox.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.nitsutech.prananox.data.PranaRepository;
import com.nitsutech.prananox.model.DaySummary;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/**
 * Custom Canvas dual-streak monthly calendar:
 * - Amber outer ring = Energy Retention day
 * - Cyan/Teal dot = Breathing session completed
 * - Red tiny X dot = Reset recorded that day
 */
public class DualCalendarView extends View {
    public interface OnDaySelectedListener {
        void onDaySelected(String dayKey, DaySummary summary);
    }

    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint retRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint breathDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint resetDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int year;
    private int monthZeroBased;
    private int firstDayOffset; // 0..6 (Mon..Sun)
    private int daysInMonth;
    private String selectedDayKey;
    private Map<String, DaySummary> summaries = new HashMap<>();
    private String[] weekdayLabels = new String[]{"M", "T", "W", "T", "F", "S", "S"};
    private OnDaySelectedListener listener;

    private float cellW = 1f;
    private float cellH = 1f;
    private float headerH = 0f;

    public DualCalendarView(Context context) {
        super(context);
        init();
    }

    public DualCalendarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public DualCalendarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float sp = getResources().getDisplayMetrics().scaledDensity;
        float dp = getResources().getDisplayMetrics().density;

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(13f * sp);
        textPaint.setColor(0xFFEAEAEA);

        headerPaint.setTextAlign(Paint.Align.CENTER);
        headerPaint.setTextSize(11f * sp);
        headerPaint.setColor(0xFF8C92A4);

        retRingPaint.setStyle(Paint.Style.STROKE);
        retRingPaint.setStrokeWidth(2.2f * dp);
        retRingPaint.setColor(0xFFF5A623);

        breathDotPaint.setStyle(Paint.Style.FILL);
        breathDotPaint.setColor(0xFF26C6DA);

        resetDotPaint.setStyle(Paint.Style.FILL);
        resetDotPaint.setColor(0xFFE05A5A);

        selectedBgPaint.setStyle(Paint.Style.FILL);
        selectedBgPaint.setColor(0xFF1E2230);
    }

    public void setWeekdayLabels(String[] labels) {
        if (labels != null && labels.length == 7) {
            this.weekdayLabels = labels;
            invalidate();
        }
    }

    public void setMonthData(int year, int monthZeroBased, Map<String, DaySummary> summaries, String selectedDayKey) {
        this.year = year;
        this.monthZeroBased = monthZeroBased;
        this.summaries = summaries == null ? new HashMap<>() : summaries;
        this.selectedDayKey = selectedDayKey;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, monthZeroBased);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int dow = cal.get(Calendar.DAY_OF_WEEK); // Sun=1..Sat=7
        firstDayOffset = (dow + 5) % 7; // Mon=0..Sun=6
        invalidate();
    }

    public void setOnDaySelectedListener(OnDaySelectedListener listener) {
        this.listener = listener;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        float dp = getResources().getDisplayMetrics().density;
        int desiredH = Math.round(28 * dp + 6 * 46 * dp);
        setMeasuredDimension(w, desiredH);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float dp = getResources().getDisplayMetrics().density;
        headerH = 26 * dp;
        cellW = w / 7f;
        cellH = (h - headerH) / 6f;

        for (int c = 0; c < 7; c++) {
            float cx = c * cellW + cellW * 0.5f;
            canvas.drawText(weekdayLabels[c], cx, headerH * 0.72f, headerPaint);
        }

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, monthZeroBased);
        String todayKey = PranaRepository.dayKeyForMs(System.currentTimeMillis());

        for (int d = 1; d <= daysInMonth; d++) {
            int idx = firstDayOffset + (d - 1);
            int row = idx / 7;
            int col = idx % 7;
            float cx = col * cellW + cellW * 0.5f;
            float cy = headerH + row * cellH + cellH * 0.45f;
            float radius = Math.min(cellW, cellH) * 0.34f;

            cal.set(Calendar.DAY_OF_MONTH, d);
            String key = PranaRepository.dayKeyForMs(cal.getTimeInMillis());
            DaySummary s = summaries.get(key);

            if (key.equals(selectedDayKey)) {
                canvas.drawCircle(cx, cy, radius * 1.18f, selectedBgPaint);
            }
            if (s != null && s.hasRetention) {
                canvas.drawCircle(cx, cy, radius, retRingPaint);
            }

            if (key.equals(todayKey)) {
                textPaint.setFakeBoldText(true);
                textPaint.setColor(0xFFFFFFFF);
            } else {
                textPaint.setFakeBoldText(false);
                textPaint.setColor(s != null && (s.hasRetention || s.breathSessions > 0) ? 0xFFEAEAEA : 0xFF6B7285);
            }
            canvas.drawText(String.valueOf(d), cx, cy + textPaint.getTextSize() * 0.35f, textPaint);

            float dotY = cy + radius + 5.5f * dp;
            if (s != null && s.breathSessions > 0 && s.hadReset) {
                canvas.drawCircle(cx - 4f * dp, dotY, 2.8f * dp, breathDotPaint);
                canvas.drawCircle(cx + 4f * dp, dotY, 2.8f * dp, resetDotPaint);
            } else if (s != null && s.breathSessions > 0) {
                canvas.drawCircle(cx, dotY, 2.9f * dp, breathDotPaint);
            } else if (s != null && s.hadReset) {
                canvas.drawCircle(cx, dotY, 2.9f * dp, resetDotPaint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP && cellW > 0 && cellH > 0) {
            float x = event.getX();
            float y = event.getY();
            if (y >= headerH) {
                int col = (int) (x / cellW);
                int row = (int) ((y - headerH) / cellH);
                int idx = row * 7 + col;
                int day = idx - firstDayOffset + 1;
                if (col >= 0 && col < 7 && day >= 1 && day <= daysInMonth) {
                    Calendar cal = Calendar.getInstance();
                    cal.set(Calendar.YEAR, year);
                    cal.set(Calendar.MONTH, monthZeroBased);
                    cal.set(Calendar.DAY_OF_MONTH, day);
                    String key = PranaRepository.dayKeyForMs(cal.getTimeInMillis());
                    selectedDayKey = key;
                    invalidate();
                    if (listener != null) {
                        listener.onDaySelected(key, summaries.get(key));
                    }
                    performClick();
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
