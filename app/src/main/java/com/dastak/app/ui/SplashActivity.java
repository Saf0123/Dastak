package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.databinding.ActivitySplashBinding;
import com.dastak.app.model.User;
import com.dastak.app.util.AuthRouter;
import com.dastak.app.util.UiUtils;

/** BOUNDARY - Splash Screen. Shows the logo, then opens Login or the right home screen. */
public class SplashActivity extends AppCompatActivity {
    private static final long SPLASH_MILLIS = 1200;

    private ActivitySplashBinding binding;
    private final AuthController authController = AuthController.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());
        binding.retryButton.setOnClickListener(v -> {
            binding.retryButton.setVisibility(View.GONE);
            route();
        });
        new Handler(Looper.getMainLooper()).postDelayed(this::route, SPLASH_MILLIS);
    }

    private void route() {
        if (!authController.isLoggedIn()) {
            openLogin();
            return;
        }
        authController.loadCurrentUser(new AuthController.LoadUserCallback() {
            @Override public void onSuccess(User user) {
                if (user.isActive()) {
                    AuthRouter.openHomeFor(SplashActivity.this, user);
                } else {
                    authController.logout();
                    openLogin();
                }
            }
            @Override public void onProfileMissing() {
                authController.logout();
                openLogin();
            }
            @Override public void onNetworkOrUnavailable() {
                UiUtils.toast(SplashActivity.this, "No connection");
                binding.retryButton.setVisibility(View.VISIBLE);
            }
            @Override public void onError(String message) {
                UiUtils.toast(SplashActivity.this, message);
                binding.retryButton.setVisibility(View.VISIBLE);
            }
        });
    }

    private void openLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
