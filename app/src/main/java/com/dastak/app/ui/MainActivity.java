package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivityMainBinding;
import com.dastak.app.model.Student;
import com.dastak.app.model.User;
import com.dastak.app.util.UiUtils;

/**
 * Home placeholder. The team replaces this with the real Home screen
 * (bottom navigation: Home, Groups, Chats, Q&A, Resources).
 * It shows the verification card that the real Home screen should also show.
 */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private final AuthController authController = AuthController.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.profileButton.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        binding.logoutButton.setOnClickListener(v -> {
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
        authController.loadCurrentUser(new Callback<User>() {
            @Override public void onSuccess(User user) {
                binding.greeting.setText("Hello, " + user.getFullName());
                if (user instanceof Student) bindStudent((Student) user);
            }
            @Override public void onError(String message) { UiUtils.toast(MainActivity.this, message); }
        });
    }

    private void bindStudent(Student s) {
        binding.statusText.setText(s.getUniversityName() + " \u00b7 " + s.getVerificationStatus().name());
        if (s.isVerified()) {
            binding.verifyCard.setVisibility(View.GONE);
            return;
        }
        binding.verifyCard.setVisibility(View.VISIBLE);
        final Class<?> target;
        switch (s.getVerificationStatus()) {
            case PENDING:
                binding.verifyTitle.setText("Verification under review");
                binding.verifyBody.setText("An admin is reviewing your student ID.");
                binding.verifyButton.setText("View status");
                target = VerificationStatusActivity.class;
                break;
            case REJECTED:
                binding.verifyTitle.setText("Verification rejected");
                binding.verifyBody.setText("See why and try again.");
                binding.verifyButton.setText("View details");
                target = VerificationStatusActivity.class;
                break;
            default:
                binding.verifyTitle.setText("Verify your account");
                binding.verifyBody.setText("Only verified students can chat, search and post questions.");
                binding.verifyButton.setText("Verify now");
                target = VerificationMethodActivity.class;
        }
        binding.verifyButton.setOnClickListener(v -> startActivity(new Intent(this, target)));
    }
}
