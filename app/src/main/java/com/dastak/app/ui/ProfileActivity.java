package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.R;
import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ProfileController;
import com.dastak.app.databinding.ActivityProfileBinding;
import com.dastak.app.model.Student;
import com.dastak.app.util.UiUtils;
import com.google.android.material.chip.Chip;

/**
 * BOUNDARY - Profile Screen.
 * Shows your own profile. If you pass an extra EXTRA_USER_ID it shows another student's profile
 * (the "Student Profile" screen of the Community module) with a Message button instead of Edit.
 */
public class ProfileActivity extends AppCompatActivity {
    public static final String EXTRA_USER_ID = "userId";

    private ActivityProfileBinding binding;
    private final ProfileController profileController = ProfileController.getInstance();
    private final AuthController authController = AuthController.getInstance();
    private String viewedUserId;
    private boolean isOwn;
    private Student current;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsetsWithHeader(binding.getRoot(), binding.header);

        String me = profileController.getCurrentUserId();
        viewedUserId = getIntent().getStringExtra(EXTRA_USER_ID);
        if (viewedUserId == null) viewedUserId = me;
        isOwn = viewedUserId != null && viewedUserId.equals(me);

        binding.backButton.setOnClickListener(v -> finish());
        binding.editButton.setOnClickListener(v -> startActivity(new Intent(this, EditProfileActivity.class)));
        binding.logoutButton.setOnClickListener(v -> logout());
        binding.badge.setOnClickListener(v -> { if (isOwn) openVerification(); });
        // TODO (Member B): open the chat with this student here (ChatController.startDirectConversation).
        binding.messageButton.setOnClickListener(v -> UiUtils.toast(this, "Chat is added by the Community module."));

        if (!isOwn) {
            binding.editButton.setVisibility(View.GONE);
            binding.logoutButton.setVisibility(View.GONE);
            binding.messageButton.setVisibility(View.VISIBLE);
            binding.privacyNote.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (viewedUserId == null) return;
        binding.progress.setVisibility(View.VISIBLE);
        profileController.getProfile(viewedUserId, new Callback<Student>() {
            @Override public void onSuccess(Student student) {
                binding.progress.setVisibility(View.GONE);
                current = student;
                bind(student);
            }
            @Override public void onError(String message) {
                binding.progress.setVisibility(View.GONE);
                UiUtils.toast(ProfileActivity.this, message);
            }
        });
    }

    private void bind(Student s) {
        binding.avatar.setText(s.getInitials());
        binding.nameText.setText(s.getFullName());
        binding.universityText.setText(s.getUniversityName());
        String degree = s.getDegreeProgram();
        binding.degreeText.setText(degree.isEmpty() ? "Not added yet"
                : degree + (s.getYearOfStudy() > 0 ? " \u00b7 Year " + s.getYearOfStudy() : ""));
        binding.cityText.setText(s.getCity() + ", " + s.getCountry());
        binding.hometownText.setText(s.getHometown().isEmpty() ? "Not added yet" : s.getHometown() + ", Pakistan");

        binding.interestsGroup.removeAllViews();
        if (s.getInterests().isEmpty()) {
            binding.interestsGroup.addView(interestChip("None yet"));
        } else {
            for (String interest : s.getInterests()) binding.interestsGroup.addView(interestChip(interest));
        }

        switch (s.getVerificationStatus()) {
            case VERIFIED:
                setBadge("Verified student", R.drawable.bg_pill_amber_solid);
                break;
            case PENDING:
                setBadge("Verification pending", R.drawable.bg_pill_white);
                break;
            case REJECTED:
                setBadge("Verification rejected", R.drawable.bg_pill_white);
                break;
            default:
                setBadge(isOwn ? "Not verified - tap to verify" : "Not verified", R.drawable.bg_pill_white);
        }
    }

    private void setBadge(String text, int backgroundRes) {
        binding.badgeText.setText(text);
        binding.badge.setBackgroundResource(backgroundRes);
    }

    private Chip interestChip(String text) {
        Chip chip = new Chip(this);
        chip.setText(text);
        chip.setClickable(false);
        chip.setCheckable(false);
        chip.setTextSize(11);
        chip.setChipBackgroundColorResource(R.color.dastak_tint);
        chip.setTextColor(getColor(R.color.dastak_green));
        chip.setChipStrokeWidth(0f);
        return chip;
    }

    private void openVerification() {
        if (current == null) return;
        switch (current.getVerificationStatus()) {
            case VERIFIED:
                break;
            case PENDING:
            case REJECTED:
                startActivity(new Intent(this, VerificationStatusActivity.class));
                break;
            default:
                startActivity(new Intent(this, VerificationMethodActivity.class));
        }
    }

    private void logout() {
        authController.logout();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
