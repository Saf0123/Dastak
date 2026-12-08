package com.dastak.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.R;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ProfileController;
import com.dastak.app.databinding.ActivityEditProfileBinding;
import com.dastak.app.model.Student;
import com.dastak.app.util.UiUtils;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * BOUNDARY - Edit Profile Screen.
 * Class diagram: ProfileScreen.submitProfileUpdate(degree, year, hometown, interests).
 */
public class EditProfileActivity extends AppCompatActivity {
    private static final String[] YEARS = {"Year 1", "Year 2", "Year 3", "Year 4", "Year 5", "Year 6", "Postgraduate"};
    private static final int MAX_INTERESTS = 8;

    private ActivityEditProfileBinding binding;
    private final ProfileController profileController = ProfileController.getInstance();
    private final List<String> interests = new ArrayList<>();
    private Student student;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.backButton.setOnClickListener(v -> finish());
        binding.yearInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, YEARS));
        binding.saveButton.setOnClickListener(v -> save());

        String uid = profileController.getCurrentUserId();
        if (uid == null) { finish(); return; }
        profileController.getProfile(uid, new Callback<Student>() {
            @Override public void onSuccess(Student s) {
                student = s;
                bind(s);
            }
            @Override public void onError(String message) { UiUtils.toast(EditProfileActivity.this, message); }
        });
    }

    private void bind(Student s) {
        binding.universityInput.setText(s.getUniversityName());
        binding.cityInput.setText(s.getCity() + ", " + s.getCountry());
        binding.degreeInput.setText(s.getDegreeProgram());
        if (s.getYearOfStudy() >= 1 && s.getYearOfStudy() <= YEARS.length) {
            binding.yearInput.setText(YEARS[s.getYearOfStudy() - 1], false);
        }
        binding.hometownInput.setText(s.getHometown());
        interests.clear();
        interests.addAll(s.getInterests());
        renderChips();
    }

    private void renderChips() {
        binding.interestsGroup.removeAllViews();
        for (final String interest : interests) {
            Chip chip = new Chip(this);
            chip.setText(interest);
            chip.setTextAppearance(R.style.Text_Dastak_Caption);
            chip.setCloseIconVisible(true);
            chip.setCheckable(false);
            chip.setChipBackgroundColorResource(R.color.dastak_tint);
            chip.setTextColor(getColor(R.color.dastak_green));
            chip.setCloseIconTintResource(R.color.dastak_green);
            chip.setChipStrokeWidth(0f);
            chip.setOnCloseIconClickListener(v -> {
                interests.remove(interest);
                renderChips();
            });
            binding.interestsGroup.addView(chip);
        }
        if (interests.size() < MAX_INTERESTS) {
            Chip add = new Chip(this);
            add.setText("Add");
            add.setTextAppearance(R.style.Text_Dastak_Caption);
            add.setChipIconResource(R.drawable.ic_add);
            add.setChipIconTintResource(R.color.dastak_green);
            add.setChipBackgroundColorResource(R.color.white);
            add.setChipStrokeColorResource(R.color.dastak_green);
            add.setChipStrokeWidth(UiUtils.dp(this, 1));
            add.setTextColor(getColor(R.color.dastak_green));
            add.setOnClickListener(v -> showAddDialog());
            binding.interestsGroup.addView(add);
        }
    }

    private void showAddDialog() {
        final EditText input = new EditText(this);
        input.setHint("e.g. Cricket");
        input.setSingleLine(true);
        int pad = UiUtils.dp(this, 20);
        input.setPadding(pad, pad / 2, pad, pad / 2);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Add an interest")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Add", (dialog, which) -> {
                    String value = input.getText().toString().trim();
                    if (value.isEmpty()) return;
                    if (value.length() > 20) { UiUtils.toast(this, "Keep it under 20 characters."); return; }
                    for (String existing : interests) {
                        if (existing.equalsIgnoreCase(value)) return;
                    }
                    interests.add(value.substring(0, 1).toUpperCase() + value.substring(1));
                    renderChips();
                })
                .show();
    }

    private void save() {
        String degree = UiUtils.text(binding.degreeInput);
        String hometown = UiUtils.text(binding.hometownInput);
        String yearText = binding.yearInput.getText() == null ? "" : binding.yearInput.getText().toString();

        binding.degreeLayout.setError(null);
        binding.yearLayout.setError(null);
        binding.hometownLayout.setError(null);

        int year = 0;
        for (int i = 0; i < YEARS.length; i++) if (YEARS[i].equals(yearText)) year = i + 1;

        boolean valid = true;
        if (degree.length() < 2) { binding.degreeLayout.setError("Enter your degree program"); valid = false; }
        if (year == 0) { binding.yearLayout.setError("Select your year of study"); valid = false; }
        if (hometown.length() < 2) { binding.hometownLayout.setError("Enter your hometown"); valid = false; }
        if (!valid || student == null) return;

        UiUtils.hideKeyboard(this);
        setLoading(true);
        profileController.updateProfile(student.getUserId(), degree, year, hometown,
                new ArrayList<>(interests), new Callback<Void>() {
                    @Override public void onSuccess(Void result) {
                        setLoading(false);
                        UiUtils.toast(EditProfileActivity.this, "Profile saved.");
                        finish();
                    }
                    @Override public void onError(String message) {
                        setLoading(false);
                        UiUtils.toast(EditProfileActivity.this, message);
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.saveButton.setEnabled(!loading);
    }
}
