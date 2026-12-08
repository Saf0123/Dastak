package com.dastak.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ProfileController;
import com.dastak.app.databinding.ActivityUploadStudentIdBinding;
import com.dastak.app.model.Student;
import com.dastak.app.model.User;
import com.dastak.app.util.ImageUtils;
import com.dastak.app.util.UiUtils;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * BOUNDARY - Upload Student ID Screen.
 * Class diagram: ProfileScreen.uploadVerificationEvidence(evidence).
 */
public class UploadStudentIdActivity extends AppCompatActivity {
    private ActivityUploadStudentIdBinding binding;
    private final AuthController authController = AuthController.getInstance();
    private final ProfileController profileController = ProfileController.getInstance();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private Student student;
    private byte[] compressed;
    private Uri cameraUri;

    private final ActivityResultLauncher<Uri> takePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraUri != null) handleImage(cameraUri);
            });

    private final ActivityResultLauncher<String> pickImage = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) handleImage(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUploadStudentIdBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.backButton.setOnClickListener(v -> finish());
        binding.cameraButton.setOnClickListener(v -> launchCamera());
        binding.galleryButton.setOnClickListener(v -> pickImage.launch("image/*"));
        binding.replaceLink.setOnClickListener(v -> showEmptyState());
        binding.submitButton.setOnClickListener(v -> submit());
        binding.submitButton.setEnabled(false);

        authController.loadCurrentUser(new Callback<User>() {
            @Override public void onSuccess(User user) {
                if (user instanceof Student) student = (Student) user;
            }
            @Override public void onError(String message) { UiUtils.toast(UploadStudentIdActivity.this, message); }
        });
    }

    private void launchCamera() {
        try {
            File dir = new File(getCacheDir(), "images");
            if (!dir.exists()) dir.mkdirs();
            File file = File.createTempFile("id_", ".jpg", dir);
            cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            takePicture.launch(cameraUri);
        } catch (IOException e) {
            UiUtils.toast(this, "Could not open the camera.");
        }
    }

    /** Shrinks the photo on a background thread, then shows the preview. */
    private void handleImage(final Uri uri) {
        setLoading(true);
        executor.execute(() -> {
            try {
                final byte[] bytes = ImageUtils.compressToJpeg(this, uri, ProfileController.MAX_FILE_BYTES);
                runOnUiThread(() -> { setLoading(false); showPreview(bytes); });
            } catch (IOException | RuntimeException e) {
                runOnUiThread(() -> {
                    setLoading(false);
                    UiUtils.toast(this, "Could not read that photo. Please try another one.");
                });
            }
        });
    }

    private void showPreview(byte[] bytes) {
        compressed = bytes;
        binding.previewImage.setImageBitmap(ImageUtils.toBitmap(bytes));
        binding.previewImage.setVisibility(View.VISIBLE);
        binding.emptyState.setVisibility(View.GONE);
        binding.fileInfoRow.setVisibility(View.VISIBLE);
        binding.fileSizeText.setText(String.format(Locale.US, "%d KB \u00b7 compressed automatically",
                bytes.length / 1024));
        binding.submitButton.setEnabled(true);
    }

    private void showEmptyState() {
        compressed = null;
        binding.previewImage.setVisibility(View.GONE);
        binding.fileInfoRow.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.VISIBLE);
        binding.submitButton.setEnabled(false);
    }

    private void submit() {
        if (compressed == null) { UiUtils.toast(this, "Add a photo of your ID first."); return; }
        if (student == null) { UiUtils.toast(this, "Please wait a moment and try again."); return; }
        setLoading(true);
        String email = authController.getFirebaseUser() == null ? "" : authController.getFirebaseUser().getEmail();
        profileController.submitVerification(student, email, ImageUtils.toBase64(compressed),
                new Callback<Void>() {
                    @Override public void onSuccess(Void result) {
                        setLoading(false);
                        startActivity(new Intent(UploadStudentIdActivity.this, VerificationStatusActivity.class));
                        finish();
                    }
                    @Override public void onError(String message) {
                        setLoading(false);
                        UiUtils.toast(UploadStudentIdActivity.this, message);
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.submitButton.setEnabled(!loading && compressed != null);
        binding.cameraButton.setEnabled(!loading);
        binding.galleryButton.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
