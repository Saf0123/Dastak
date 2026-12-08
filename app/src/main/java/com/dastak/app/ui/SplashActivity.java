package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivitySplashBinding;
import com.dastak.app.model.User;
import com.dastak.app.util.AuthRouter;
import com.dastak.app.util.UiUtils;

/** BOUNDARY - Splash Screen. Shows the logo, then opens Login or the right home screen. */
public class SplashActivity extends AppCompatActivity {
    private static final long SPLASH_MILLIS = 1200;

    private final AuthController authController = AuthController.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());
        new Handler(Looper.getMainLooper()).postDelayed(this::route, SPLASH_MILLIS);
    }

    private void route() {
        if (!authController.isLoggedIn()) {
            openLogin();
            return;
        }
        authController.loadCurrentUser(new Callback<User>() {
            @Override public void onSuccess(User user) {
                if (user.getState().canBrowse()) {
                    AuthRouter.openHomeFor(SplashActivity.this, user);
                } else {
                    authController.logout();
                    openLogin();
                }
            }
            @Override public void onError(String message) {
                authController.logout();
                openLogin();
            }
        });
    }

    private void openLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
