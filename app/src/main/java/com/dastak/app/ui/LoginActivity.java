package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivityLoginBinding;
import com.dastak.app.model.User;
import com.dastak.app.util.AuthRouter;
import com.dastak.app.util.UiUtils;
import com.dastak.app.util.Validators;

/** BOUNDARY - Login Screen. Class diagram: AuthScreen.submitLogin(email, password). */
public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;
    private final AuthController authController = AuthController.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.loginButton.setOnClickListener(v -> submitLogin());
        binding.forgotPasswordLink.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));
        binding.registerLink.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void submitLogin() {
        String email = UiUtils.text(binding.emailInput);
        String password = binding.passwordInput.getText() == null
                ? "" : binding.passwordInput.getText().toString();

        binding.emailLayout.setError(null);
        binding.passwordLayout.setError(null);
        boolean valid = true;
        if (!Validators.isValidEmail(email)) {
            binding.emailLayout.setError("Enter a valid e-mail address");
            valid = false;
        }
        if (password.isEmpty()) {
            binding.passwordLayout.setError("Enter your password");
            valid = false;
        }
        if (!valid) return;

        UiUtils.hideKeyboard(this);
        setLoading(true);
        authController.login(email, password, new Callback<User>() {
            @Override public void onSuccess(User user) {
                setLoading(false);
                AuthRouter.openHomeFor(LoginActivity.this, user);
            }
            @Override public void onError(String message) {
                setLoading(false);
                binding.passwordLayout.setError(message);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.loginButton.setEnabled(!loading);
    }
}
