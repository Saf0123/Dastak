package com.dastak.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivityForgotPasswordBinding;
import com.dastak.app.util.UiUtils;
import com.dastak.app.util.Validators;

/** BOUNDARY - Forgot Password Screen. Class diagram (to add): AuthScreen.requestPasswordReset(email). */
public class ForgotPasswordActivity extends AppCompatActivity {
    private ActivityForgotPasswordBinding binding;
    private final AuthController authController = AuthController.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.backButton.setOnClickListener(v -> finish());
        binding.backToLoginLink.setOnClickListener(v -> finish());
        binding.sendButton.setOnClickListener(v -> requestReset());
    }

    private void requestReset() {
        String email = UiUtils.text(binding.emailInput);
        binding.emailLayout.setError(null);
        if (!Validators.isValidEmail(email)) {
            binding.emailLayout.setError("Enter a valid e-mail address");
            return;
        }
        UiUtils.hideKeyboard(this);
        setLoading(true);
        authController.requestPasswordReset(email, new Callback<Void>() {
            @Override public void onSuccess(Void result) {
                setLoading(false);
                UiUtils.toast(ForgotPasswordActivity.this,
                        "If an account exists for this e-mail, a reset link is on its way.");
                finish();
            }
            @Override public void onError(String message) {
                setLoading(false);
                binding.emailLayout.setError(message);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.sendButton.setEnabled(!loading);
    }
}
