package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ModerationController;
import com.dastak.app.databinding.ActivityAdminDashboardBinding;
import com.dastak.app.util.UiUtils;

/** BOUNDARY - Admin Dashboard: counts of pending verifications/open reports and admin shortcuts. */
public class AdminDashboardActivity extends AppCompatActivity {
    private ActivityAdminDashboardBinding binding;
    private final AuthController authController = AuthController.getInstance();
    private final ModerationController moderationController = ModerationController.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        setButtonsEnabled(false);

        View.OnClickListener openVerifications = v ->
                startActivity(new Intent(this, VerificationRequestsActivity.class));
        View.OnClickListener openReports = v ->
                startActivity(new Intent(this, ReportsListActivity.class));

        binding.cardPendingVerifications.setOnClickListener(openVerifications);
        binding.verificationsButton.setOnClickListener(openVerifications);
        binding.cardOpenReports.setOnClickListener(openReports);
        binding.reportsButton.setOnClickListener(openReports);
        binding.createGroupButton.setOnClickListener(v ->
                startActivity(new Intent(this, CreateGroupActivity.class)));
        binding.publishArticleButton.setOnClickListener(v ->
                startActivity(new Intent(this, PublishArticleActivity.class)));
        binding.retryButton.setOnClickListener(v -> loadDashboard());

        binding.adminLogoutButton.setOnClickListener(v -> {
            authController.logout();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboard();
    }

    private void loadDashboard() {
        binding.progress.setVisibility(View.VISIBLE);
        binding.errorBox.setVisibility(View.GONE);
        AdminGuard.requireAdmin(this, admin -> {
            if (isFinishing() || isDestroyed()) return;
            binding.adminGreeting.setText("Admin: " + admin.getFullName());
            setButtonsEnabled(true);
            moderationController.getDashboardCounts(new Callback<ModerationController.DashboardCounts>() {
                @Override
                public void onSuccess(ModerationController.DashboardCounts counts) {
                    if (isFinishing() || isDestroyed()) return;
                    binding.progress.setVisibility(View.GONE);
                    binding.pendingCountText.setText(String.valueOf(counts.pendingVerifications));
                    binding.openReportsCountText.setText(String.valueOf(counts.openReports));
                }

                @Override
                public void onError(String message) {
                    if (isFinishing() || isDestroyed()) return;
                    binding.progress.setVisibility(View.GONE);
                    binding.errorText.setText(message);
                    binding.errorBox.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    private void setButtonsEnabled(boolean enabled) {
        binding.cardPendingVerifications.setEnabled(enabled);
        binding.cardOpenReports.setEnabled(enabled);
        binding.verificationsButton.setEnabled(enabled);
        binding.reportsButton.setEnabled(enabled);
        binding.createGroupButton.setEnabled(enabled);
        binding.publishArticleButton.setEnabled(enabled);
    }
}
