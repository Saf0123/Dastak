package com.dastak.app.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.databinding.ActivitySplashBinding;
import com.dastak.app.model.User;
import com.dastak.app.util.AuthRouter;
import com.dastak.app.util.UiUtils;

/** BOUNDARY - Splash Screen. The door opens, the light floods the screen, then the app opens. */
public class SplashActivity extends AppCompatActivity {
    private static final long LOAD_TIMEOUT_MS = 10_000L;

    private final AuthController authController = AuthController.getInstance();
    private final Handler timeoutHandler = new Handler(Looper.getMainLooper());
    private ActivitySplashBinding binding;
    private AnimatorSet doorAnimation;
    private Runnable timeoutRunnable;
    private boolean animationDone = false;
    private Runnable destination;          // set when the sign-in check has finished
    private int routeAttempt = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.retryButton.setOnClickListener(v -> {
            binding.retryButton.setVisibility(View.GONE);
            animationDone = false;
            destination = null;
            resetDoorVisuals();
            route();
            binding.doorGroup.post(this::playDoorAnimation);
        });

        route();                                         // check sign-in while the door plays
        binding.doorGroup.post(this::playDoorAnimation); // wait until the views are measured
    }

    private void playDoorAnimation() {
        if (isFinishing() || isDestroyed()) return;
        stopDoorAnimation();
        resetDoorVisuals();

        float density = getResources().getDisplayMetrics().density;

        // Hinge on the LEFT edge of the opening (x = 40 of the 140-wide drawable).
        View leaf = binding.doorLeaf;
        leaf.setCameraDistance(8000f * density);         // gentle 3D perspective
        leaf.setPivotX(leaf.getWidth() * 40f / 140f);
        leaf.setPivotY(leaf.getHeight() / 2f);

        // The zoom goes into the middle of the opening.
        View door = binding.doorGroup;
        door.setPivotX(door.getWidth() * 0.5f);
        door.setPivotY(door.getHeight() * 0.48f);

        // 1. The leaf swings open (about 0.7 s) and the white light appears behind it.
        //    If the door swings TOWARD you instead of away, change -78f to 78f.
        ObjectAnimator swing = ObjectAnimator.ofFloat(leaf, View.ROTATION_Y, 0f, -78f);
        swing.setDuration(700);
        swing.setInterpolator(new AccelerateDecelerateInterpolator());
        ObjectAnimator glow = ObjectAnimator.ofFloat(binding.doorGlow, View.ALPHA, 0f, 1f);
        glow.setDuration(700);
        ObjectAnimator haloAlpha = ObjectAnimator.ofFloat(binding.doorHalo, View.ALPHA, 0f, 1f);
        haloAlpha.setDuration(700);
        ObjectAnimator haloScaleX = ObjectAnimator.ofFloat(binding.doorHalo, View.SCALE_X, 0.75f, 1.15f);
        haloScaleX.setDuration(700);
        haloScaleX.setInterpolator(new AccelerateDecelerateInterpolator());
        ObjectAnimator haloScaleY = ObjectAnimator.ofFloat(binding.doorHalo, View.SCALE_Y, 0.75f, 1.15f);
        haloScaleY.setDuration(700);
        haloScaleY.setInterpolator(new AccelerateDecelerateInterpolator());

        // 2. Zoom through the doorway (0.55 s), the text fades, the light floods the screen.
        ObjectAnimator zoomX = ObjectAnimator.ofFloat(door, View.SCALE_X, 1f, 9f);
        ObjectAnimator zoomY = ObjectAnimator.ofFloat(door, View.SCALE_Y, 1f, 9f);
        zoomX.setDuration(550);
        zoomY.setDuration(550);
        zoomX.setInterpolator(new AccelerateInterpolator(1.6f));
        zoomY.setInterpolator(new AccelerateInterpolator(1.6f));
        ObjectAnimator fadeText = ObjectAnimator.ofFloat(binding.splashText, View.ALPHA, 1f, 0f);
        fadeText.setDuration(250);
        ObjectAnimator flood = ObjectAnimator.ofFloat(binding.amberFlash, View.ALPHA, 0f, 1f);
        flood.setDuration(200);
        flood.setStartDelay(350);

        doorAnimation = new AnimatorSet();
        doorAnimation.play(swing).with(glow).with(haloAlpha).with(haloScaleX).with(haloScaleY);
        doorAnimation.play(zoomX).after(swing);
        doorAnimation.play(zoomX).with(zoomY).with(fadeText).with(flood);
        doorAnimation.setStartDelay(400);                // a short pause on the closed door
        doorAnimation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                animationDone = true;
                goWhenReady();
            }
        });
        doorAnimation.start();
    }

    private void route() {
        cancelTimeout();
        final int attempt = ++routeAttempt;

        if (!authController.isLoggedIn()) {
            finishRoute(this::openLogin);
            return;
        }

        timeoutRunnable = () -> {
            if (attempt != routeAttempt || isFinishing() || isDestroyed()) return;
            routeAttempt++; // ignore late callbacks from the timed-out attempt
            showRetry("No connection");
        };
        timeoutHandler.postDelayed(timeoutRunnable, LOAD_TIMEOUT_MS);

        authController.loadCurrentUser(new AuthController.LoadUserCallback() {
            @Override public void onSuccess(final User user) {
                if (attempt != routeAttempt || isFinishing() || isDestroyed()) return;
                cancelTimeout();
                if (user.getState().canBrowse()) {
                    finishRoute(() -> AuthRouter.openHomeFor(SplashActivity.this, user));
                } else {
                    authController.logout();
                    finishRoute(SplashActivity.this::openLogin);
                }
            }

            @Override public void onProfileMissing() {
                if (attempt != routeAttempt || isFinishing() || isDestroyed()) return;
                cancelTimeout();
                authController.logout();
                finishRoute(SplashActivity.this::openLogin);
            }

            @Override public void onNetworkOrUnavailable() {
                if (attempt != routeAttempt || isFinishing() || isDestroyed()) return;
                cancelTimeout();
                showRetry("No connection");
            }

            @Override public void onError(String message) {
                if (attempt != routeAttempt || isFinishing() || isDestroyed()) return;
                cancelTimeout();
                showRetry(message);
            }
        });
    }

    private void showRetry(String message) {
        if (isFinishing() || isDestroyed()) return;
        destination = null;
        stopDoorAnimation();
        resetDoorVisuals();
        UiUtils.toast(this, message);
        binding.retryButton.setVisibility(View.VISIBLE);
        binding.retryButton.bringToFront();
    }

    private void resetDoorVisuals() {
        binding.amberFlash.setAlpha(0f);
        binding.doorGroup.setScaleX(1f);
        binding.doorGroup.setScaleY(1f);
        binding.doorLeaf.setRotationY(0f);
        binding.doorGlow.setAlpha(0f);
        binding.doorHalo.setAlpha(0f);
        binding.doorHalo.setScaleX(0.75f);
        binding.doorHalo.setScaleY(0.75f);
        binding.splashText.setAlpha(1f);
    }

    private void stopDoorAnimation() {
        if (doorAnimation != null) {
            doorAnimation.removeAllListeners();
            doorAnimation.cancel();
            doorAnimation = null;
        }
    }

    private void cancelTimeout() {
        if (timeoutRunnable != null) {
            timeoutHandler.removeCallbacks(timeoutRunnable);
            timeoutRunnable = null;
        }
    }

    /** Remember where to go; open it as soon as the animation has also finished. */
    private void finishRoute(Runnable action) {
        if (isFinishing() || isDestroyed()) return;
        destination = action;
        goWhenReady();
    }

    private void goWhenReady() {
        if (isFinishing() || isDestroyed()) return;
        if (animationDone && destination != null) {
            Runnable action = destination;
            destination = null;
            action.run();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }
    }

    private void openLogin() {
        if (isFinishing() || isDestroyed()) return;
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        cancelTimeout();
        stopDoorAnimation();
        super.onDestroy();
    }
}
