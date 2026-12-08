package com.dastak.app.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ModerationController;
import com.dastak.app.databinding.ActivityVerificationReviewBinding;
import com.dastak.app.model.Student;
import com.dastak.app.model.VerificationRequest;
import com.dastak.app.model.VerificationStatus;
import com.dastak.app.util.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** BOUNDARY - Admin Verification Review: view student details + ID photo, approve or reject. */
public class VerificationReviewActivity extends AppCompatActivity {
    public static final String EXTRA_REQUEST_ID = "requestId";

    private ActivityVerificationReviewBinding binding;
    private final ModerationController moderationController = ModerationController.getInstance();

    private String requestId;
    private VerificationRequest request;
    private Student student;
    private boolean approvedDone = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVerificationReviewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        requestId = getIntent().getStringExtra(EXTRA_REQUEST_ID);

        binding.backButton.setOnClickListener(v -> finish());
        binding.retryButton.setOnClickListener(v -> loadDetails());
        binding.approveButton.setOnClickListener(v -> confirmApprove());
        binding.rejectButton.setOnClickListener(v -> showRejectDialog());
        binding.retryAutoJoinButton.setOnClickListener(v -> retryAutoJoin());
        binding.doneButton.setOnClickListener(v -> finish());

        loadDetails();
    }

    private void loadDetails() {
        binding.progress.setVisibility(View.VISIBLE);
        binding.errorBox.setVisibility(View.GONE);
        binding.contentScroll.setVisibility(View.GONE);

        AdminGuard.requireAdmin(this, admin ->
                moderationController.getVerificationDetails(requestId,
                        new Callback<ModerationController.VerificationDetails>() {
                            @Override
                            public void onSuccess(ModerationController.VerificationDetails details) {
                                if (isFinishing() || isDestroyed()) return;
                                binding.progress.setVisibility(View.GONE);
                                binding.contentScroll.setVisibility(View.VISIBLE);
                                request = details.request;
                                student = details.student;
                                bind(details);
                            }

                            @Override
                            public void onError(String message) {
                                if (isFinishing() || isDestroyed()) return;
                                binding.progress.setVisibility(View.GONE);
                                binding.errorText.setText(message);
                                binding.errorBox.setVisibility(View.VISIBLE);
                            }
                        }));
    }

    private void bind(ModerationController.VerificationDetails details) {
        VerificationRequest req = details.request;
        Student s = details.student;

        String name = s != null && !s.getFullName().isEmpty() ? s.getFullName() : req.getStudentName();
        binding.studentNameText.setText(name);
        binding.emailText.setText(req.getEmail().isEmpty() ? "No email provided" : req.getEmail());

        String uni = s != null && s.getUniversityName() != null && !s.getUniversityName().isEmpty()
                ? s.getUniversityName() : req.getUniversityName();
        binding.universityText.setText(uni.isEmpty() ? "University not listed" : uni);

        if (s != null) {
            binding.locationText.setText(s.livesInLine()
                    + (s.getHometown().isEmpty() ? "" : " \u00b7 From " + s.getHometown()));
            binding.degreeText.setText(s.degreeLine().isEmpty() ? "Degree not added yet" : s.degreeLine());
        } else {
            binding.locationText.setText("Student profile unavailable");
            binding.degreeText.setText("");
        }
        binding.submittedText.setText("Submitted " + UiUtils.timeAgo(req.getSubmittedAt())
                + " \u00b7 Status: " + req.getStatus().name());

        Bitmap bmp = decodeBase64(details.imageBase64);
        if (bmp != null) {
            binding.idImage.setImageBitmap(bmp);
            binding.idImage.setVisibility(View.VISIBLE);
            binding.noImageText.setVisibility(View.GONE);
        } else {
            binding.idImage.setImageDrawable(null);
            binding.idImage.setVisibility(View.GONE);
            binding.noImageText.setVisibility(View.VISIBLE);
        }

        boolean pending = req.getStatus() == VerificationStatus.PENDING && !approvedDone;
        binding.actionsRow.setVisibility(pending ? View.VISIBLE : View.GONE);
    }

    private void confirmApprove() {
        if (request == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Approve verification?")
                .setMessage("Mark " + binding.studentNameText.getText() + " as VERIFIED, remove the ID image, and add them to default groups?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Approve", (d, w) -> submitDecision(true, ""))
                .show();
    }

    private void showRejectDialog() {
        if (request == null) return;
        final EditText input = new EditText(this);
        input.setHint("Reason (required, e.g. Blurry student ID photo)");
        input.setMinLines(2);
        int pad = UiUtils.dp(this, 20);
        input.setPadding(pad, pad / 2, pad, pad / 2);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Reject verification")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reject", (d, w) -> {
                    String reason = input.getText() == null ? "" : input.getText().toString().trim();
                    if (reason.isEmpty()) {
                        UiUtils.toast(this, "A rejection reason is required.");
                        return;
                    }
                    submitDecision(false, reason);
                })
                .show();
    }

    private void submitDecision(final boolean approve, final String reason) {
        setBusy(true);
        moderationController.reviewVerification(request, student, approve, reason,
                new ModerationController.ReviewCallback() {
                    @Override
                    public void onComplete(boolean wasApproved, String autoJoinWarning) {
                        if (isFinishing() || isDestroyed()) return;
                        setBusy(false);
                        if (!wasApproved) {
                            UiUtils.toast(VerificationReviewActivity.this, "Verification rejected.");
                            finish();
                            return;
                        }
                        if (autoJoinWarning == null || autoJoinWarning.isEmpty()) {
                            UiUtils.toast(VerificationReviewActivity.this, "Student verified and added to default groups.");
                            finish();
                            return;
                        }
                        // Keep approval and show warning with retry for auto-join.
                        approvedDone = true;
                        binding.actionsRow.setVisibility(View.GONE);
                        binding.autoJoinWarningText.setText(autoJoinWarning);
                        binding.autoJoinWarningBox.setVisibility(View.VISIBLE);
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) return;
                        setBusy(false);
                        UiUtils.toast(VerificationReviewActivity.this, message);
                    }
                });
    }

    private void retryAutoJoin() {
        if (request == null) return;
        String uid = student != null ? student.getUserId() : request.getStudentId();
        String city = student != null && student.getCity() != null ? student.getCity() : "";
        String uni = student != null && student.getUniversityName() != null
                ? student.getUniversityName() : request.getUniversityName();

        setBusy(true);
        moderationController.retryAutoJoin(uid, city, uni, new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (isFinishing() || isDestroyed()) return;
                setBusy(false);
                UiUtils.toast(VerificationReviewActivity.this, "Default groups added.");
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                setBusy(false);
                binding.autoJoinWarningText.setText("Still could not add default groups: " + message);
            }
        });
    }

    private void setBusy(boolean busy) {
        binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.approveButton.setEnabled(!busy);
        binding.rejectButton.setEnabled(!busy);
        binding.retryAutoJoinButton.setEnabled(!busy);
    }

    private static Bitmap decodeBase64(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            byte[] bytes = Base64.decode(raw, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
