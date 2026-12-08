package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ModerationController;
import com.dastak.app.databinding.ActivityVerificationRequestsBinding;
import com.dastak.app.model.VerificationRequest;
import com.dastak.app.util.UiUtils;

import java.util.List;

/** BOUNDARY - Admin list of pending student ID verification requests. */
public class VerificationRequestsActivity extends AppCompatActivity {
    private ActivityVerificationRequestsBinding binding;
    private final ModerationController moderationController = ModerationController.getInstance();
    private VerificationRequestAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVerificationRequestsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.backButton.setOnClickListener(v -> finish());
        binding.retryButton.setOnClickListener(v -> loadRequests());

        adapter = new VerificationRequestAdapter(req -> {
            Intent i = new Intent(this, VerificationReviewActivity.class);
            i.putExtra(VerificationReviewActivity.EXTRA_REQUEST_ID, req.getRequestId());
            startActivity(i);
        });
        binding.requestsList.setLayoutManager(new LinearLayoutManager(this));
        binding.requestsList.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadRequests();
    }

    private void loadRequests() {
        binding.progress.setVisibility(View.VISIBLE);
        binding.errorBox.setVisibility(View.GONE);
        binding.emptyText.setVisibility(View.GONE);

        AdminGuard.requireAdmin(this, admin ->
                moderationController.getPendingVerifications(new Callback<List<VerificationRequest>>() {
                    @Override
                    public void onSuccess(List<VerificationRequest> result) {
                        if (isFinishing() || isDestroyed()) return;
                        binding.progress.setVisibility(View.GONE);
                        adapter.submit(result);
                        binding.emptyText.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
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
}
