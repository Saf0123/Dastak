package com.dastak.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivityRegisterBinding;
import com.dastak.app.model.Student;
import com.dastak.app.model.University;
import com.dastak.app.util.AuthRouter;
import com.dastak.app.util.UiUtils;
import com.dastak.app.util.Validators;

import java.util.ArrayList;
import java.util.List;

/**
 * BOUNDARY - Register Screen.
 * Class diagram: AuthScreen.submitRegistration(fullName, email, password, universityId).
 */
public class RegisterActivity extends AppCompatActivity {
    private ActivityRegisterBinding binding;
    private final AuthController authController = AuthController.getInstance();
    private final List<University> universities = new ArrayList<>();
    private University selectedUniversity;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.backButton.setOnClickListener(v -> finish());
        binding.loginLink.setOnClickListener(v -> finish());
        binding.registerButton.setOnClickListener(v -> submitRegistration());

        loadUniversities();
    }

    private void loadUniversities() {
        authController.getUniversities(new Callback<List<University>>() {
            @Override public void onSuccess(List<University> result) {
                universities.clear();
                universities.addAll(result);
                ArrayAdapter<University> adapter = new ArrayAdapter<>(RegisterActivity.this,
                        android.R.layout.simple_list_item_1, universities);
                binding.universityInput.setAdapter(adapter);
                binding.universityInput.setOnItemClickListener((parent, view, position, id) -> {
                    selectedUniversity = universities.get(position);
                    binding.universityLayout.setError(null);
                });
            }
            @Override public void onError(String message) {
                binding.universityLayout.setError("Could not load universities. " + message);
            }
        });
    }

    private void submitRegistration() {
        String fullName = UiUtils.text(binding.fullNameInput);
        String email = UiUtils.text(binding.emailInput);
        String password = binding.passwordInput.getText() == null
                ? "" : binding.passwordInput.getText().toString();

        binding.fullNameLayout.setError(null);
        binding.universityLayout.setError(null);
        binding.emailLayout.setError(null);
        binding.passwordLayout.setError(null);

        boolean valid = true;
        if (fullName.length() < 2) {
            binding.fullNameLayout.setError("Enter your full name");
            valid = false;
        }
        if (selectedUniversity == null) {
            binding.universityLayout.setError("Select your university");
            valid = false;
        }
        if (!Validators.isValidEmail(email)) {
            binding.emailLayout.setError("Enter a valid e-mail address");
            valid = false;
        }
        if (!Validators.isValidPassword(password)) {
            binding.passwordLayout.setError("Use at least 8 characters");
            valid = false;
        }
        if (!valid) return;

        UiUtils.hideKeyboard(this);
        setLoading(true);
        authController.registerStudent(fullName, email, password, selectedUniversity,
                new Callback<Student>() {
                    @Override public void onSuccess(Student student) {
                        setLoading(false);
                        AuthRouter.openAfterRegister(RegisterActivity.this);
                    }
                    @Override public void onError(String message) {
                        setLoading(false);
                        binding.emailLayout.setError(message);
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.registerButton.setEnabled(!loading);
    }
}
