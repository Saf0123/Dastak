package com.dastak.app.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.dastak.app.R;
import com.dastak.app.controller.CachingResourceProxy;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ResourceController;
import com.dastak.app.controller.ResourceRepository;
import com.dastak.app.model.ResourceArticle;
import com.dastak.app.model.Topics;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;

import java.util.List;

/** BOUNDARY / CLIENT (Proxy pattern) - Screen 14: Article Details. */
public class ArticleDetailsFragment extends Fragment {
    private final ResourceRepository repository = CachingResourceProxy.getInstance();

    private String articleId;
    private ProgressBar progress;
    private View errorBox;
    private TextView errorText;
    private View contentScroll;

    private TextView categoryPill;
    private TextView countryPill;
    private TextView titleText;
    private TextView reviewedText;
    private TextView outdatedPill;
    private TextView bodyText;
    private TextView stepsHeading;
    private LinearLayout stepsContainer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_article_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        articleId = getArguments() == null ? null : getArguments().getString(NavArgs.ARTICLE_ID);

        progress = view.findViewById(R.id.progress);
        errorBox = view.findViewById(R.id.error_box);
        errorText = view.findViewById(R.id.tv_error);
        contentScroll = view.findViewById(R.id.content_scroll);

        categoryPill = view.findViewById(R.id.tv_category);
        countryPill = view.findViewById(R.id.tv_country);
        titleText = view.findViewById(R.id.tv_title);
        reviewedText = view.findViewById(R.id.tv_reviewed);
        outdatedPill = view.findViewById(R.id.tv_outdated);
        bodyText = view.findViewById(R.id.tv_body);
        stepsHeading = view.findViewById(R.id.tv_steps_heading);
        stepsContainer = view.findViewById(R.id.steps_container);

        view.findViewById(R.id.btn_back).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        view.findViewById(R.id.btn_retry).setOnClickListener(v -> loadArticle());

        loadArticle();
    }

    private void loadArticle() {
        if (articleId == null) return;
        progress.setVisibility(View.VISIBLE);
        errorBox.setVisibility(View.GONE);
        contentScroll.setVisibility(View.GONE);

        repository.getArticle(articleId, new Callback<ResourceArticle>() {
            @Override
            public void onSuccess(ResourceArticle article) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                contentScroll.setVisibility(View.VISIBLE);
                bind(article);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                errorText.setText(message);
                errorBox.setVisibility(View.VISIBLE);
            }
        });
    }

    private void bind(ResourceArticle a) {
        categoryPill.setText(Topics.categoryLabel(a.getCategory()));
        countryPill.setText(a.getCountry());
        titleText.setText(a.getTitle());
        reviewedText.setText("Reviewed " + UiUtils.monthYear(a.getLastReviewed()));
        boolean outdated = ResourceController.articleReviewMonths(a.getLastReviewed()) > 12;
        outdatedPill.setVisibility(outdated ? View.VISIBLE : View.GONE);

        String body = !a.getContent().isEmpty() ? a.getContent() : a.getSummary();
        bodyText.setText(body);

        List<String> steps = a.getSteps();
        stepsContainer.removeAllViews();
        if (steps.isEmpty()) {
            stepsHeading.setVisibility(View.GONE);
            return;
        }
        stepsHeading.setVisibility(View.VISIBLE);
        for (int i = 0; i < steps.size(); i++) {
            addStepRow(i + 1, steps.get(i));
        }
    }

    private void addStepRow(int number, String text) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = UiUtils.dp(requireContext(), 12);
        row.setLayoutParams(rowLp);

        TextView badge = new TextView(requireContext());
        int size = UiUtils.dp(requireContext(), 28);
        badge.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        badge.setGravity(Gravity.CENTER);
        badge.setBackgroundResource(R.drawable.bg_circle_tint);
        badge.setText(String.valueOf(number));
        badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.dastak_green));
        badge.setTextSize(13f);
        badge.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.poppins_semibold));

        TextView label = new TextView(requireContext());
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textLp.setMarginStart(UiUtils.dp(requireContext(), 12));
        label.setLayoutParams(textLp);
        label.setText(text);
        label.setTextColor(ContextCompat.getColor(requireContext(), R.color.dastak_ink));
        label.setTextSize(14f);
        label.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.poppins));

        row.addView(badge);
        row.addView(label);
        stepsContainer.addView(row);
    }
}
