package com.dastak.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.dastak.app.R;
import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ForumController;
import com.dastak.app.model.Question;
import com.dastak.app.model.Student;
import com.dastak.app.model.Topics;
import com.dastak.app.model.User;
import com.dastak.app.util.UiUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/** BOUNDARY - Screen 11: Ask Question with title, details, up to 3 topics, and locked country. */
public class AskQuestionFragment extends Fragment {
    public static final String RESULT_QUESTION_POSTED = "question_posted";

    private final ForumController forumController = ForumController.getInstance();
    private final AuthController authController = AuthController.getInstance();

    private EditText titleInput;
    private EditText detailsInput;
    private ChipGroup topicChips;
    private TextView countryText;
    private ProgressBar progress;
    private MaterialButton postButton;

    private final List<String> selectedTopics = new ArrayList<>();
    private Student currentStudent;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_ask_question, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        titleInput = view.findViewById(R.id.et_title);
        detailsInput = view.findViewById(R.id.et_details);
        topicChips = view.findViewById(R.id.chip_topics);
        countryText = view.findViewById(R.id.tv_country);
        progress = view.findViewById(R.id.progress);
        postButton = view.findViewById(R.id.btn_post);

        setupTopics();

        view.findViewById(R.id.btn_back).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        postButton.setOnClickListener(v -> submitQuestion());

        authController.loadCurrentUser(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!isAdded()) return;
                if (user instanceof Student) {
                    currentStudent = (Student) user;
                    String c = currentStudent.getCountry();
                    countryText.setText(c == null || c.isEmpty() ? "Not set" : c);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private void setupTopics() {
        topicChips.removeAllViews();
        for (final String code : Topics.askQuestionTopics()) {
            final Chip chip = new Chip(requireContext());
            chip.setText(Topics.topicLabel(code));
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setChipBackgroundColorResource(R.color.cm_chip_bg);
            chip.setChipStrokeColorResource(R.color.cm_chip_stroke);
            chip.setChipStrokeWidth(UiUtils.dp(requireContext(), 1));
            chip.setTextColor(ContextCompat.getColorStateList(requireContext(), R.color.cm_chip_text));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    if (selectedTopics.size() >= Question.MAX_TOPICS) {
                        chip.setChecked(false);
                        UiUtils.toast(getContext(), "Choose up to " + Question.MAX_TOPICS + " topics.");
                        return;
                    }
                    if (!selectedTopics.contains(code)) selectedTopics.add(code);
                } else {
                    selectedTopics.remove(code);
                }
            });
            topicChips.addView(chip);
        }
    }

    private void submitQuestion() {
        if (currentStudent != null && !currentStudent.getState().canPostQuestion()) {
            VerificationPromptHelper.show(requireContext(), currentStudent.getState().message());
            return;
        }
        String title = titleInput.getText() == null ? "" : titleInput.getText().toString().trim();
        String details = detailsInput.getText() == null ? "" : detailsInput.getText().toString().trim();

        setLoading(true);
        forumController.postQuestion(title, details, selectedTopics, new Callback<Question>() {
            @Override
            public void onSuccess(Question result) {
                if (!isAdded()) return;
                setLoading(false);
                UiUtils.toast(getContext(), "Question posted.");
                getParentFragmentManager().setFragmentResult(RESULT_QUESTION_POSTED, new Bundle());
                NavHostFragment.findNavController(AskQuestionFragment.this).navigateUp();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                setLoading(false);
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        postButton.setEnabled(!loading);
    }
}
