package com.dastak.app.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ForumController;
import com.dastak.app.model.Question;
import com.dastak.app.model.Student;
import com.dastak.app.model.Topics;
import com.dastak.app.model.User;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** BOUNDARY - Screen 9: Q&A Questions List with search, topic chips, country selector, and + Ask. */
public class QuestionsListFragment extends Fragment {
    private static final String ALL_COUNTRIES = "All countries";
    private static final String[] BASE_COUNTRIES = {
            ALL_COUNTRIES, "United Kingdom", "United States", "Canada", "Australia", "Germany", "Ireland"
    };

    private final ForumController forumController = ForumController.getInstance();
    private final AuthController authController = AuthController.getInstance();

    private EditText searchInput;
    private ChipGroup topicChips;
    private TextView countryLabel;
    private ProgressBar progress;
    private View errorBox;
    private TextView errorText;
    private TextView emptyText;
    private RecyclerView questionsListView;
    private QuestionAdapter adapter;

    private String selectedTopic = Topics.ALL;
    private String selectedCountry = "";
    private boolean defaultCountryLoaded = false;
    private boolean suppressFilterReload = false;
    private boolean scrollToTopOnNextLoad = false;
    private Student currentStudent;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_questions_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        searchInput = view.findViewById(R.id.et_search);
        topicChips = view.findViewById(R.id.chip_topics);
        countryLabel = view.findViewById(R.id.tv_country);
        progress = view.findViewById(R.id.progress);
        errorBox = view.findViewById(R.id.error_box);
        errorText = view.findViewById(R.id.tv_error);
        emptyText = view.findViewById(R.id.tv_empty);

        adapter = new QuestionAdapter(q -> {
            Bundle args = new Bundle();
            args.putString(NavArgs.QUESTION_ID, q.getQuestionId());
            NavHostFragment.findNavController(this).navigate(R.id.questionDetailsFragment, args);
        });
        questionsListView = view.findViewById(R.id.questions_list);
        questionsListView.setLayoutManager(new LinearLayoutManager(requireContext()));
        questionsListView.setAdapter(adapter);

        setupTopicChips();
        if (defaultCountryLoaded) {
            countryLabel.setText(selectedCountry.isEmpty() ? ALL_COUNTRIES : selectedCountry);
        }

        getParentFragmentManager().setFragmentResultListener(
                AskQuestionFragment.RESULT_QUESTION_POSTED,
                getViewLifecycleOwner(),
                (key, bundle) -> {
                    scrollToTopOnNextLoad = true;
                    selectedTopic = Topics.ALL;
                    if (currentStudent != null) {
                        selectedCountry = currentStudent.getCountry() == null ? "" : currentStudent.getCountry();
                        countryLabel.setText(selectedCountry.isEmpty() ? ALL_COUNTRIES : selectedCountry);
                    }
                    suppressFilterReload = true;
                    if (searchInput.getText() != null && searchInput.getText().length() > 0) {
                        searchInput.setText("");
                    }
                    selectTopicChip(Topics.ALL);
                    suppressFilterReload = false;
                });

        view.findViewById(R.id.btn_country).setOnClickListener(v -> showCountryPicker());
        view.findViewById(R.id.btn_retry).setOnClickListener(v -> loadQuestions());
        view.findViewById(R.id.fab_ask).setOnClickListener(v -> onAskClicked());

        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                loadQuestions();
                return true;
            }
            return false;
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (defaultCountryLoaded && !suppressFilterReload) loadQuestions();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        authController.loadCurrentUser(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!isAdded()) return;
                adapter.setCurrentUid(user.getUserId());
                if (user instanceof Student) {
                    currentStudent = (Student) user;
                    if (!defaultCountryLoaded) {
                        defaultCountryLoaded = true;
                        selectedCountry = currentStudent.getCountry() == null ? "" : currentStudent.getCountry();
                        countryLabel.setText(selectedCountry.isEmpty() ? ALL_COUNTRIES : selectedCountry);
                    }
                } else if (!defaultCountryLoaded) {
                    defaultCountryLoaded = true;
                }
                loadQuestions();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                if (!defaultCountryLoaded) defaultCountryLoaded = true;
                loadQuestions();
            }
        });
    }

    private void setupTopicChips() {
        topicChips.removeAllViews();
        for (final String code : Topics.qaFilterTopics()) {
            Chip chip = new Chip(requireContext());
            chip.setText(Topics.topicLabel(code));
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setChipBackgroundColorResource(R.color.cm_chip_bg);
            chip.setChipStrokeColorResource(R.color.cm_chip_stroke);
            chip.setChipStrokeWidth(UiUtils.dp(requireContext(), 1));
            chip.setTextColor(ContextCompat.getColorStateList(requireContext(), R.color.cm_chip_text));
            chip.setTag(code);
            if (selectedTopic.equals(code)) chip.setChecked(true);
            topicChips.addView(chip);
        }
        topicChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            View checked = group.findViewById(checkedIds.get(0));
            if (checked != null && checked.getTag() instanceof String) {
                selectedTopic = (String) checked.getTag();
                if (!suppressFilterReload) loadQuestions();
            }
        });
    }

    private void selectTopicChip(String code) {
        for (int i = 0; i < topicChips.getChildCount(); i++) {
            View child = topicChips.getChildAt(i);
            if (child instanceof Chip && code.equals(child.getTag())) {
                ((Chip) child).setChecked(true);
                return;
            }
        }
    }

    private void showCountryPicker() {
        List<String> options = new ArrayList<>(Arrays.asList(BASE_COUNTRIES));
        if (currentStudent != null && currentStudent.getCountry() != null
                && !currentStudent.getCountry().trim().isEmpty()
                && !options.contains(currentStudent.getCountry())) {
            options.add(1, currentStudent.getCountry());
        }
        final String[] arr = options.toArray(new String[0]);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Country")
                .setItems(arr, (d, which) -> {
                    String choice = arr[which];
                    selectedCountry = ALL_COUNTRIES.equals(choice) ? "" : choice;
                    countryLabel.setText(choice);
                    loadQuestions();
                })
                .create();
        dialog.show();
    }

    private void loadQuestions() {
        progress.setVisibility(View.VISIBLE);
        errorBox.setVisibility(View.GONE);
        emptyText.setVisibility(View.GONE);
        String query = searchInput.getText() == null ? "" : searchInput.getText().toString().trim();

        forumController.searchQuestions(query, selectedTopic, selectedCountry,
                new Callback<List<Question>>() {
                    @Override
                    public void onSuccess(List<Question> result) {
                        if (!isAdded()) return;
                        progress.setVisibility(View.GONE);
                        adapter.submit(result);
                        emptyText.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
                        if (scrollToTopOnNextLoad) {
                            scrollToTopOnNextLoad = false;
                            questionsListView.scrollToPosition(0);
                        }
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

    private void onAskClicked() {
        if (currentStudent != null && !currentStudent.getState().canPostQuestion()) {
            VerificationPromptHelper.show(requireContext(), currentStudent.getState().message());
            return;
        }
        NavHostFragment.findNavController(this).navigate(R.id.askQuestionFragment);
    }
}
