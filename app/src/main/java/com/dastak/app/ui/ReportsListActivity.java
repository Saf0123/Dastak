package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.dastak.app.R;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ModerationController;
import com.dastak.app.databinding.ActivityReportsListBinding;
import com.dastak.app.model.Report;
import com.dastak.app.model.ReportStatus;
import com.dastak.app.util.UiUtils;

import java.util.List;

/** BOUNDARY - Admin list of reports filtered by OPEN, RESOLVED, or DISMISSED. */
public class ReportsListActivity extends AppCompatActivity {
    private ActivityReportsListBinding binding;
    private final ModerationController moderationController = ModerationController.getInstance();
    private ReportAdapter adapter;
    private ReportStatus selectedStatus = ReportStatus.OPEN;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReportsListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.backButton.setOnClickListener(v -> finish());
        binding.retryButton.setOnClickListener(v -> loadReports());

        adapter = new ReportAdapter(report -> {
            Intent i = new Intent(this, ReportDetailsActivity.class);
            i.putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.getReportId());
            startActivity(i);
        });
        binding.reportsList.setLayoutManager(new LinearLayoutManager(this));
        binding.reportsList.setAdapter(adapter);

        binding.statusChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipResolved) selectedStatus = ReportStatus.RESOLVED;
            else if (id == R.id.chipDismissed) selectedStatus = ReportStatus.DISMISSED;
            else selectedStatus = ReportStatus.OPEN;
            loadReports();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadReports();
    }

    private void loadReports() {
        binding.progress.setVisibility(View.VISIBLE);
        binding.errorBox.setVisibility(View.GONE);
        binding.emptyText.setVisibility(View.GONE);

        AdminGuard.requireAdmin(this, admin ->
                moderationController.getReports(selectedStatus, new Callback<List<Report>>() {
                    @Override
                    public void onSuccess(List<Report> result) {
                        if (isFinishing() || isDestroyed()) return;
                        binding.progress.setVisibility(View.GONE);
                        adapter.submit(result);
                        if (result.isEmpty()) {
                            binding.emptyText.setText("No " + selectedStatus.label().toLowerCase() + " reports.");
                            binding.emptyText.setVisibility(View.VISIBLE);
                        }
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
