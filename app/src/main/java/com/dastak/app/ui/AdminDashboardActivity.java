package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivityAdminDashboardBinding;
import com.dastak.app.model.User;
import com.dastak.app.util.UiUtils;

/** BOUNDARY - Admin Dashboard (placeholder for now; the real screen is built in Phase 5). */
public class AdminDashboardActivity extends AppCompatActivity {
    private ActivityAdminDashboardBinding binding;
    private final AuthController authController = AuthController.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.adminLogoutButton.setOnClickListener(v -> {
            authController.logout();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        authController.loadCurrentUser(new Callback<User>() {
            @Override public void onSuccess(User user) {
                binding.adminGreeting.setText("Admin: " + user.getFullName());
            }
            @Override public void onError(String message) { UiUtils.toast(AdminDashboardActivity.this, message); }
        });
    }
}
