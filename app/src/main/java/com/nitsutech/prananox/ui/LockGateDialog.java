package com.nitsutech.prananox.ui;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.nitsutech.prananox.R;
import com.nitsutech.prananox.data.PranaRepository;

/**
 * Discreet PIN / Biometric privacy gate shown only when user enables app lock.
 */
public class LockGateDialog extends Dialog {
    public interface UnlockListener {
        void onUnlocked();
    }

    private final FragmentActivity activity;
    private final PranaRepository repo;
    private final UnlockListener listener;
    private final StringBuilder digits = new StringBuilder();
    private TextView dotsView;
    private TextView errView;

    public LockGateDialog(@NonNull FragmentActivity activity, PranaRepository repo, UnlockListener listener) {
        super(activity, R.style.Theme_PranaNox_FullDialog);
        this.activity = activity;
        this.repo = repo;
        this.listener = listener;
        setCancelable(false);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_lock_gate);

        dotsView = findViewById(R.id.lock_dots);
        errView = findViewById(R.id.lock_error);
        View bioBtn = findViewById(R.id.btn_lock_biometric);

        int[] numIds = new int[]{
                R.id.key_0, R.id.key_1, R.id.key_2, R.id.key_3, R.id.key_4,
                R.id.key_5, R.id.key_6, R.id.key_7, R.id.key_8, R.id.key_9
        };
        for (int i = 0; i < numIds.length; i++) {
            final String d = String.valueOf(i);
            Button b = findViewById(numIds[i]);
            b.setOnClickListener(v -> appendDigit(d));
        }
        findViewById(R.id.key_del).setOnClickListener(v -> {
            if (digits.length() > 0) {
                digits.deleteCharAt(digits.length() - 1);
                errView.setText("");
                updateDots();
            }
        });

        boolean bioReady = repo.isBiometricEnabled() && canUseBiometric(activity);
        bioBtn.setVisibility(bioReady ? View.VISIBLE : View.INVISIBLE);
        bioBtn.setOnClickListener(v -> showBiometric());

        updateDots();
        if (bioReady) {
            dotsView.post(this::showBiometric);
        }
    }

    private void appendDigit(String d) {
        if (digits.length() >= 4) return;
        digits.append(d);
        errView.setText("");
        updateDots();
        if (digits.length() == 4) {
            if (repo.verifyPin(digits.toString())) {
                dismiss();
                if (listener != null) listener.onUnlocked();
            } else {
                digits.setLength(0);
                errView.setText(R.string.lock_wrong_pin);
                updateDots();
            }
        }
    }

    private void updateDots() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            if (i > 0) sb.append("   ");
            sb.append(i < digits.length() ? "●" : "○");
        }
        dotsView.setText(sb.toString());
    }

    public static boolean canUseBiometric(Context ctx) {
        BiometricManager bm = BiometricManager.from(ctx);
        int res = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG
                | BiometricManager.Authenticators.BIOMETRIC_WEAK);
        return res == BiometricManager.BIOMETRIC_SUCCESS;
    }

    private void showBiometric() {
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(activity.getString(R.string.app_name))
                .setSubtitle(activity.getString(R.string.lock_biometric_subtitle))
                .setNegativeButtonText(activity.getString(R.string.lock_use_pin))
                .build();
        BiometricPrompt prompt = new BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        dismiss();
                        if (listener != null) listener.onUnlocked();
                    }
                });
        prompt.authenticate(info);
    }
}
