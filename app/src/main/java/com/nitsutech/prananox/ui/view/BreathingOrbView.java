package com.nitsutech.prananox.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.nitsutech.prananox.model.BreathPhase;

/**
 * Pure OLED Canvas breathing orb with concentric energy halos,
 * phase progress arc, subtle Mula Bandha upward pulse ring,
 * and ultra-low amber/red Night Mode support.
 */
public class BreathingOrbView extends View {
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringProgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bandhaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    private float orbScale = 0.25f;
    private float phaseProgress = 0f;
    private int accentColor = 0xFFF5A623;
    private boolean nightMode = false;
    private boolean bandhaActive = false;
    private BreathPhase phase = BreathPhase.REST;
    private String centerText = "";
    private String subText = "";
    private float shimmerTick = 0f;

    public BreathingOrbView(Context context) {
        super(context);
        init();
    }

    public BreathingOrbView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BreathingOrbView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        ringTrackPaint.setStyle(Paint.Style.STROKE);
        ringTrackPaint.setStrokeCap(Paint.Cap.ROUND);
        ringProgPaint.setStyle(Paint.Style.STROKE);
        ringProgPaint.setStrokeCap(Paint.Cap.ROUND);
        bandhaPaint.setStyle(Paint.Style.STROKE);

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setFakeBoldText(true);
        subPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setAccentColor(int color) {
        this.accentColor = color;
        invalidate();
    }

    public void setNightMode(boolean nightMode) {
        this.nightMode = nightMode;
        invalidate();
    }

    public void updateState(float orbScale, float phaseProgress, BreathPhase phase,
                            boolean bandhaActive, String centerText, String subText) {
        this.orbScale = Math.max(0f, Math.min(1f, orbScale));
        this.phaseProgress = Math.max(0f, Math.min(1f, phaseProgress));
        this.phase = phase;
        this.bandhaActive = bandhaActive;
        this.centerText = centerText == null ? "" : centerText;
        this.subText = subText == null ? "" : subText;
        this.shimmerTick += 0.06f;
        invalidate();
    }

    private int activeColor() {
        if (nightMode) return 0xFFB83214; // ultra-calm deep amber/red
        return accentColor;
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(color), Color.green(color), Color.blue(color));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float maxR = Math.min(w, h) * 0.43f;
        float minR = maxR * 0.38f;
        float curR = minR + (maxR * 0.80f - minR) * orbScale;
        int col = activeColor();
        float alphaMul = nightMode ? 0.58f : 1.0f;

        // 1. Soft outer ambient halo
        float haloR = curR * 1.48f;
        RadialGradient haloGrad = new RadialGradient(
                cx, cy, haloR,
                new int[]{
                        withAlpha(col, Math.round(72 * alphaMul)),
                        withAlpha(col, Math.round(28 * alphaMul)),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        );
        haloPaint.setShader(haloGrad);
        canvas.drawCircle(cx, cy, haloR, haloPaint);

        // 2. Subtle outer progress track ring
        float stroke = Math.max(4f, maxR * 0.038f);
        float arcR = maxR * 0.98f;
        arcRect.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR);
        ringTrackPaint.setStrokeWidth(stroke);
        ringTrackPaint.setColor(withAlpha(col, Math.round(45 * alphaMul)));
        canvas.drawArc(arcRect, 0f, 360f, false, ringTrackPaint);

        // 3. Active progress arc
        ringProgPaint.setStrokeWidth(stroke);
        ringProgPaint.setColor(withAlpha(col, Math.round(215 * alphaMul)));
        float sweep = 360f * phaseProgress;
        if (sweep > 0.5f) {
            canvas.drawArc(arcRect, -90f, sweep, false, ringProgPaint);
        }

        // 4. Inner luminous core orb
        RadialGradient coreGrad = new RadialGradient(
                cx, cy - curR * 0.18f, curR * 1.1f,
                new int[]{
                        withAlpha(nightMode ? 0xFFD44B27 : Color.WHITE, Math.round(210 * alphaMul)),
                        withAlpha(col, Math.round(165 * alphaMul)),
                        withAlpha(col, Math.round(70 * alphaMul))
                },
                new float[]{0f, 0.42f, 1f},
                Shader.TileMode.CLAMP
        );
        corePaint.setShader(coreGrad);
        canvas.drawCircle(cx, cy, curR, corePaint);

        // 5. Upward pulsing ring when Mula Bandha cue is active
        if (bandhaActive && (phase == BreathPhase.HOLD_FULL || phase == BreathPhase.INHALE)) {
            float wave = (float) ((Math.sin(shimmerTick) + 1.0) * 0.5);
            float bR = curR + (arcR - curR) * wave;
            bandhaPaint.setStrokeWidth(Math.max(2f, stroke * 0.55f));
            bandhaPaint.setColor(withAlpha(col, Math.round((130 - 95 * wave) * alphaMul)));
            canvas.drawCircle(cx, cy, bR, bandhaPaint);
        }

        // 6. Center countdown / label text
        float mainSize = maxR * 0.34f;
        labelPaint.setTextSize(mainSize);
        labelPaint.setColor(nightMode ? 0xFFE07452 : 0xFFFFFFFF);
        float textBaseY = cy + mainSize * 0.32f - (subText.isEmpty() ? 0f : maxR * 0.05f);
        canvas.drawText(centerText, cx, textBaseY, labelPaint);

        if (!subText.isEmpty()) {
            float subSize = maxR * 0.115f;
            subPaint.setTextSize(subSize);
            subPaint.setColor(nightMode ? 0xFFBA5A3D : 0xCCFFFFFF);
            canvas.drawText(subText, cx, textBaseY + subSize * 1.45f, subPaint);
        }
    }
}
