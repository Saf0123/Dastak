package com.dastak.app.ui;

import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.model.Administrator;
import com.dastak.app.model.User;
import com.dastak.app.util.UiUtils;

/** Helper ensuring only an active ADMIN account can access Admin Panel screens. */
public final class AdminGuard {
    public interface OnAdminReady {
        void onReady(User admin);
    }

    private AdminGuard() { }

    public static void requireAdmin(final AppCompatActivity activity, final OnAdminReady onReady) {
        final AuthController auth = AuthController.getInstance();
        if (!auth.isLoggedIn()) {
            redirectToLogin(activity);
            return;
        }
        auth.loadCurrentUser(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (!user.getState().canBrowse()) {
                    auth.logout();
                    UiUtils.toast(activity, user.getState().message());
                    redirectToLogin(activity);
                    return;
                }
                boolean isAdmin = user instanceof Administrator || "ADMIN".equals(user.getRole());
                if (!isAdmin) {
                    UiUtils.toast(activity, "Administrator access only.");
                    activity.finish();
                    return;
                }
                if (onReady != null) onReady.onReady(user);
            }

            @Override
            public void onError(String message) {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                UiUtils.toast(activity, message);
                activity.finish();
            }
        });
    }

    private static void redirectToLogin(AppCompatActivity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
