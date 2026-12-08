package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.R;
import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivityVerificationMethodBinding;
import com.dastak.app.model.Student;
import com.dastak.app.model.University;
import com.dastak.app.model.User;
import com.dastak.app.util.AuthRouter;
import com.dastak.app.util.UiUtils;

/** BOUNDARY - Verification Method Screen (university e-mail or student ID). */
public class VerificationMethodActivity extends AppCompatActivity {
    public static final String EXTRA_FIRST_TIME = "firstTime";
    private static final int METHOD_EMAIL = 0;
    private static final int METHOD_ID = 1;

    private ActivityVerificationMethodBinding binding;
    private final AuthController authController = AuthController.getInstance();
    private int selected = METHOD_EMAIL;
    private boolean emailAllowed = true;
    private boolean firstTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVerificationMethodBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());
        firstTime = getIntent().getBooleanExtra(EXTRA_FIRST_TIME, false);

        binding.backButton.setOnClickListener(v -> leave());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { leave(); }
        });
        binding.skipLink.setOnClickListener(v -> AuthRouter.openStudentHome(this));
        binding.cardEmail.setOnClickListener(v -> { if (emailAllowed) select(METHOD_EMAIL); });
        binding.cardId.setOnClickListener(v -> select(METHOD_ID));
        binding.continueButton.setOnClickListener(v -> next());

        select(METHOD_EMAIL);
        checkEmailDomain();
    }

    private void leave() {
        if (firstTime) AuthRouter.openStudentHome(this);
        else finish();
    }

    /** The e-mail option only works if the registered e-mail ends with the university's domain. */
    private void checkEmailDomain() {
        authController.loadCurrentUser(new Callback<User>() {
            @Override public void onSuccess(User user) {
                if (!(user instanceof Student)) return;
                final Student student = (Student) user;
                authController.getUniversity(student.getUniversityId(), new Callback<University>() {
                    @Override public void onSuccess(University university) {
                        if (!university.isValidEmailDomain(student.getEmail())) {
                            emailAllowed = false;
                            binding.cardEmail.setAlpha(0.5f);
                            binding.emailHint.setVisibility(View.VISIBLE);
                            binding.emailHint.setText("Your e-mail must end with @"
                                    + university.getEmailDomain() + " to use this option.");
                            select(METHOD_ID);
                        }
                    }
                    @Override public void onError(String message) {
                        Log.w("Dastak", "checkEmailDomain getUniversity failed: " + message);
                    }
                });
            }
            @Override public void onError(String message) {
                Log.w("Dastak", "checkEmailDomain loadCurrentUser failed: " + message);
            }
        });
    }

    private void select(int method) {
        selected = method;
        boolean email = method == METHOD_EMAIL;
        binding.cardEmail.setBackgroundResource(email ? R.drawable.bg_card_selected : R.drawable.bg_card);
        binding.radioEmail.setImageResource(email ? R.drawable.ic_radio_on : R.drawable.ic_radio_off);
        binding.cardId.setBackgroundResource(email ? R.drawable.bg_card : R.drawable.bg_card_selected);
        binding.radioId.setImageResource(email ? R.drawable.ic_radio_off : R.drawable.ic_radio_on);
    }

    private void next() {
        Class<?> target = selected == METHOD_EMAIL ? EmailVerificationActivity.class
                : UploadStudentIdActivity.class;
        startActivity(new Intent(this, target));
    }
}
