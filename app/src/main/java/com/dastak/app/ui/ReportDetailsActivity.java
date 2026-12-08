package com.dastak.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.R;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.DismissReportCommand;
import com.dastak.app.controller.ModerationCommand;
import com.dastak.app.controller.ModerationController;
import com.dastak.app.controller.RemoveAndSuspendCommand;
import com.dastak.app.controller.ResolveReportCommand;
import com.dastak.app.databinding.ActivityReportDetailsBinding;
import com.dastak.app.model.AccountStatus;
import com.dastak.app.model.ReportStatus;
import com.dastak.app.util.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * BOUNDARY (Command invoker) - Admin Report Details screen.
 * Confirms each moderation decision and invokes Dismiss/Resolve/RemoveAndSuspend Command objects.
 */
public class ReportDetailsActivity extends AppCompatActivity {
    public static final String EXTRA_REPORT_ID = "reportId";

    private ActivityReportDetailsBinding binding;
    private final ModerationController moderationController = ModerationController.getInstance();

    private String reportId;
    private String currentAdminUid = "";
    private ModerationController.ReportDetails details;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReportDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        reportId = getIntent().getStringExtra(EXTRA_REPORT_ID);

        binding.backButton.setOnClickListener(v -> finish());
        binding.retryButton.setOnClickListener(v -> loadDetails());
        binding.dismissButton.setOnClickListener(v -> confirmDismiss());
        binding.resolveButton.setOnClickListener(v -> confirmResolve());
        binding.removeSuspendButton.setOnClickListener(v -> confirmRemoveAndSuspend());

        loadDetails();
    }

    private void loadDetails() {
        binding.progress.setVisibility(View.VISIBLE);
        binding.errorBox.setVisibility(View.GONE);
        binding.contentScroll.setVisibility(View.GONE);

        AdminGuard.requireAdmin(this, admin -> {
            currentAdminUid = admin.getUserId();
            moderationController.getReportDetails(reportId,
                    new Callback<ModerationController.ReportDetails>() {
                        @Override
                        public void onSuccess(ModerationController.ReportDetails result) {
                            if (isFinishing() || isDestroyed()) return;
                            binding.progress.setVisibility(View.GONE);
                            binding.contentScroll.setVisibility(View.VISIBLE);
                            details = result;
                            bind(result);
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

    private void bind(ModerationController.ReportDetails d) {
        binding.targetTypePill.setText(d.report.getTargetType());
        binding.statusPill.setText(d.report.getStatus().name());
        binding.statusPill.setBackgroundResource(d.report.getStatus() == ReportStatus.OPEN
                ? R.drawable.bg_pill_amber : R.drawable.bg_pill_tint);

        binding.reasonText.setText("Reason: " + (d.report.getReason().isEmpty() ? "Other" : d.report.getReason()));
        binding.reporterText.setText("Reported by " + d.reporterName + " \u00b7 "
                + UiUtils.timeAgo(d.report.getCreatedAt()));

        if (d.authorName.isEmpty()) {
            binding.authorText.setText("Author: Unknown");
        } else {
            String statusTag = d.authorAccountStatus == AccountStatus.SUSPENDED ? " (SUSPENDED)" : "";
            binding.authorText.setText("Author: " + d.authorName + statusTag);
        }

        if (!d.contentMissingReason.isEmpty()) {
            binding.missingContentText.setText(d.contentMissingReason);
            binding.missingContentBox.setVisibility(View.VISIBLE);
        } else {
            binding.missingContentBox.setVisibility(View.GONE);
        }

        if (!d.contentTitle.isEmpty()) {
            binding.contentTitleText.setText(d.contentTitle);
            binding.contentTitleText.setVisibility(View.VISIBLE);
        } else {
            binding.contentTitleText.setVisibility(View.GONE);
        }
        binding.contentBodyText.setText(d.contentText.isEmpty()
                ? "(No content text available)" : d.contentText);
        binding.hiddenStateText.setVisibility(d.contentHidden ? View.VISIBLE : View.GONE);

        if (!d.report.getAdminNote().isEmpty()) {
            binding.adminNoteInput.setText(d.report.getAdminNote());
        }

        boolean isOpen = d.report.getStatus() == ReportStatus.OPEN;
        binding.adminNoteInput.setEnabled(isOpen);
        binding.actionsGroup.setVisibility(isOpen ? View.VISIBLE : View.GONE);

        if (isOpen) {
            binding.resolveButton.setEnabled(d.contentFound);
            boolean canSuspend = d.contentFound
                    && !d.authorId.isEmpty()
                    && !d.authorId.equals(currentAdminUid)
                    && !"ADMIN".equalsIgnoreCase(d.authorRole);
            binding.removeSuspendButton.setEnabled(canSuspend);
        }
    }

    private void confirmDismiss() {
        if (details == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Dismiss report?")
                .setMessage("Mark this report as DISMISSED without hiding content or suspending the author?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Dismiss", (d, w) -> runCommand(
                        new DismissReportCommand(moderationController, details.report, noteText(),
                                actionCallback("Report dismissed."))))
                .show();
    }

    private void confirmResolve() {
        if (details == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Resolve and hide content?")
                .setMessage("Hide this " + details.report.getTargetType() + " from all students and mark the report RESOLVED?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Hide & resolve", (d, w) -> runCommand(
                        new ResolveReportCommand(moderationController, details.report, noteText(),
                                actionCallback("Content hidden and report resolved."))))
                .show();
    }

    private void confirmRemoveAndSuspend() {
        if (details == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Remove content and suspend author?")
                .setMessage("Hide this " + details.report.getTargetType() + ", mark the report RESOLVED, and suspend "
                        + (details.authorName.isEmpty() ? "the author" : details.authorName) + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove & suspend", (d, w) -> runCommand(
                        new RemoveAndSuspendCommand(moderationController, details.report, noteText(),
                                actionCallback("Content hidden and author suspended."))))
                .show();
    }

    private void runCommand(ModerationCommand command) {
        setBusy(true);
        command.execute();
    }

    private Callback<Void> actionCallback(final String successMsg) {
        return new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (isFinishing() || isDestroyed()) return;
                setBusy(false);
                UiUtils.toast(ReportDetailsActivity.this, successMsg);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                setBusy(false);
                UiUtils.toast(ReportDetailsActivity.this, message);
            }
        };
    }

    private String noteText() {
        return UiUtils.text(binding.adminNoteInput);
    }

    private void setBusy(boolean busy) {
        binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.dismissButton.setEnabled(!busy);
        if (!busy && details != null) {
            binding.resolveButton.setEnabled(details.contentFound);
            boolean canSuspend = details.contentFound
                    && !details.authorId.isEmpty()
                    && !details.authorId.equals(currentAdminUid)
                    && !"ADMIN".equalsIgnoreCase(details.authorRole);
            binding.removeSuspendButton.setEnabled(canSuspend);
        } else {
            binding.resolveButton.setEnabled(false);
            binding.removeSuspendButton.setEnabled(false);
        }
    }
}
