package com.dastak.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.controller.CachingResourceProxy;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivityPublishArticleBinding;
import com.dastak.app.model.ResourceArticle;
import com.dastak.app.model.Topics;
import com.dastak.app.util.UiUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** BOUNDARY - Screen 8: Admin Publish Article screen. */
public class PublishArticleActivity extends AppCompatActivity {
    private static final String[] COUNTRIES = {
            "United Kingdom", "United States", "Canada", "Australia", "Germany", "Ireland", "Malaysia"
    };

    private ActivityPublishArticleBinding binding;
    private final CachingResourceProxy resourceProxy = CachingResourceProxy.getInstance();
    private final List<String> categoryCodes = Topics.publishCategories();
    private String selectedCategory = Topics.BANKING;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPublishArticleBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.backButton.setOnClickListener(v -> finish());

        List<String> labels = new ArrayList<>();
        for (String code : categoryCodes) labels.add(Topics.categoryLabel(code));
        binding.categoryInput.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, labels));
        binding.categoryInput.setText(Topics.categoryLabel(selectedCategory), false);
        binding.categoryInput.setOnItemClickListener((parent, view, position, id) -> {
            selectedCategory = categoryCodes.get(position);
            binding.categoryLayout.setError(null);
        });

        binding.countryInput.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, COUNTRIES));
        binding.countryInput.setText(COUNTRIES[0], false);

        String today = new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date());
        binding.reviewDateHint.setText("Last reviewed will be set to " + today);

        binding.publishButton.setEnabled(false);
        binding.publishButton.setOnClickListener(v -> publish());
        AdminGuard.requireAdmin(this, admin -> {
            if (!isFinishing() && !isDestroyed()) binding.publishButton.setEnabled(true);
        });
    }

    private void publish() {
        String title = UiUtils.text(binding.titleInput);
        String country = binding.countryInput.getText() == null
                ? "" : binding.countryInput.getText().toString().trim();
        String content = UiUtils.text(binding.contentInput);

        binding.titleLayout.setError(null);
        binding.countryLayout.setError(null);
        binding.contentLayout.setError(null);

        boolean valid = true;
        if (title.length() < 4) {
            binding.titleLayout.setError("Enter a title (at least 4 characters)");
            valid = false;
        }
        if (country.isEmpty()) {
            binding.countryLayout.setError("Select a country");
            valid = false;
        }
        if (content.length() < 20) {
            binding.contentLayout.setError("Write at least 20 characters of guide content");
            valid = false;
        }
        if (!valid) return;

        UiUtils.hideKeyboard(this);
        setLoading(true);
        resourceProxy.publishArticle(title, selectedCategory, country, content,
                new Callback<ResourceArticle>() {
                    @Override
                    public void onSuccess(ResourceArticle result) {
                        setLoading(false);
                        UiUtils.toast(PublishArticleActivity.this, "Article published.");
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        setLoading(false);
                        UiUtils.toast(PublishArticleActivity.this, message);
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.publishButton.setEnabled(!loading);
    }
}
