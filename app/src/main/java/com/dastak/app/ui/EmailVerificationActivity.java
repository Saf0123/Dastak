package com.dastak.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivityEmailVerificationBinding;
import com.dastak.app.model.Student;
import com.dastak.app.model.User;
import com.dastak.app.util.UiUtils;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;

/**
 * BOUNDARY - Email Verification Screen.
 * Class diagram: AuthScreen.showVerificationPrompt(). Firebase sends the link;
 * AuthController.verifyUniversityEmail checks it and marks the student VERIFIED.
 */
public class EmailVerificationActivity extends AppCompatActivity {
    private static final long RESEND_SECONDS = 45;

    private ActivityEmailVerificationBinding binding;
    private final AuthController authController = AuthController.getInstance();
    private CountDownTimer timer;
    private boolean canResend = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEmailVerificationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        FirebaseUser user = authController.getFirebaseUser();
        binding.emailText.setText(user == null ? "" : user.getEmail());

        binding.backButton.setOnClickListener(v -> finish());
        binding.openEmailButton.setOnClickListener(v -> openEmailApp());
        binding.verifiedButton.setOnClickListener(v -> checkVerified());
        binding.resendText.setOnClickListener(v -> { if (canResend) sendEmail(); });
        binding.useIdLink.setOnClickListener(v -> {
            startActivity(new Intent(this, UploadStudentIdActivity.class));
            finish();
        });

        // Send the link once when the screen first opens (not again after a screen rotation).
        if (savedInstanceState == null) sendEmail();
        else startTimer();
    }

    private void sendEmail() {
        startTimer();
        authController.sendVerificationEmail(new Callback<Void>() {
            @Override public void onSuccess(Void result) {
                UiUtils.toast(EmailVerificationActivity.this, "Verification link sent.");
            }
            @Override public void onError(String message) {
                UiUtils.toast(EmailVerificationActivity.this, message);
            }
        });
    }

    private void startTimer() {
        canResend = false;
        if (timer != null) timer.cancel();
        timer = new CountDownTimer(RESEND_SECONDS * 1000, 1000) {
            @Override public void onTick(long millisLeft) {
                binding.resendText.setText(String.format(Locale.US, "Resend link in 0:%02d",
                        millisLeft / 1000));
            }
            @Override public void onFinish() {
                canResend = true;
                binding.resendText.setText("Resend link");
                binding.resendText.setTextColor(getColor(com.dastak.app.R.color.dastak_green));
            }
        }.start();
    }

    private void openEmailApp() {
        try {
            startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL));
        } catch (ActivityNotFoundException e) {
            UiUtils.toast(this, "No e-mail app found. Open your e-mail manually.");
        }
    }

    private void checkVerified() {
        setLoading(true);
        authController.loadCurrentUser(new Callback<User>() {
            @Override public void onSuccess(User user) {
                if (!(user instanceof Student)) { setLoading(false); return; }
                authController.verifyUniversityEmail((Student) user, new Callback<Void>() {
                    @Override public void onSuccess(Void result) {
                        setLoading(false);
                        startActivity(new Intent(EmailVerificationActivity.this,
                                VerificationStatusActivity.class));
                        finish();
                    }
                    @Override public void onError(String message) {
                        setLoading(false);
                        UiUtils.toast(EmailVerificationActivity.this, message);
                    }
                }, new Callback<String>() {
                    @Override public void onSuccess(String warning) {
                        UiUtils.toast(EmailVerificationActivity.this,
                                "Verified, but could not join default groups: " + warning);
                    }
                    @Override public void onError(String m) { }
                });
            }
            @Override public void onError(String message) {
                setLoading(false);
                UiUtils.toast(EmailVerificationActivity.this, message);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.verifiedButton.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}
