package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.R;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ProfileController;
import com.dastak.app.databinding.ActivityVerificationStatusBinding;
import com.dastak.app.model.Student;
import com.dastak.app.util.AuthRouter;
import com.dastak.app.util.UiUtils;

/**
 * BOUNDARY - Verification Status Screen.
 * Class diagram: ProfileScreen.showVerificationStatus(status). Shows Pending, Verified or Rejected.
 */
public class VerificationStatusActivity extends AppCompatActivity {
    private ActivityVerificationStatusBinding binding;
    private final ProfileController profileController = ProfileController.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVerificationStatusBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.backButton.setOnClickListener(v -> AuthRouter.openStudentHome(this));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { AuthRouter.openStudentHome(VerificationStatusActivity.this); }
        });
        binding.pendingHomeButton.setOnClickListener(v -> AuthRouter.openStudentHome(this));
        binding.verifiedHomeButton.setOnClickListener(v -> AuthRouter.openStudentHome(this));
        binding.newIdButton.setOnClickListener(v -> startActivity(new Intent(this, UploadStudentIdActivity.class)));
        binding.otherMethodLink.setOnClickListener(v -> startActivity(new Intent(this, VerificationMethodActivity.class)));
    }

    /** Reloaded every time the screen is shown, so an admin's decision appears straight away. */
    @Override
    protected void onResume() {
        super.onResume();
        String uid = profileController.getCurrentUserId();
        if (uid == null) return;
        binding.progress.setVisibility(View.VISIBLE);
        profileController.getProfile(uid, new Callback<Student>() {
            @Override public void onSuccess(Student student) {
                binding.progress.setVisibility(View.GONE);
                show(student);
            }
            @Override public void onError(String message) {
                binding.progress.setVisibility(View.GONE);
                UiUtils.toast(VerificationStatusActivity.this, message);
            }
        });
    }

    private void show(Student student) {
        binding.pendingGroup.setVisibility(View.GONE);
        binding.verifiedGroup.setVisibility(View.GONE);
        binding.rejectedGroup.setVisibility(View.GONE);
        switch (student.getVerificationStatus()) {
            case PENDING:
                showStepper();
                binding.pendingGroup.setVisibility(View.VISIBLE);
                break;
            case VERIFIED:
                binding.verifiedGroup.setVisibility(View.VISIBLE);
                break;
            case REJECTED:
                String reason = student.getRejectionReason();
                binding.rejectionReasonText.setText(reason == null || reason.isEmpty()
                        ? "No reason was given." : reason);
                binding.rejectedGroup.setVisibility(View.VISIBLE);
                break;
            default: // UNVERIFIED: nothing to show yet, send the student to choose a method
                startActivity(new Intent(this, VerificationMethodActivity.class));
                finish();
        }
    }

    /** Submitted = done, Under review = active, Decision = still to come. */
    private void showStepper() {
        binding.step1.setBackgroundResource(R.drawable.bg_step_done);
        binding.step2.setBackgroundResource(R.drawable.bg_step_active);
        binding.step3.setBackgroundResource(R.drawable.bg_step_todo);
        binding.line1.setBackgroundResource(R.color.dastak_green);
        binding.line2.setBackgroundResource(R.color.dastak_border);
    }
}
