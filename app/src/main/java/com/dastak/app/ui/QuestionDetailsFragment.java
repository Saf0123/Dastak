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
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.controller.AcceptedFirstSort;
import com.dastak.app.controller.AnswerSort;
import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ForumController;
import com.dastak.app.controller.MostUpvotedSort;
import com.dastak.app.controller.NewestSort;
import com.dastak.app.model.Answer;
import com.dastak.app.model.Question;
import com.dastak.app.model.Student;
import com.dastak.app.model.Topics;
import com.dastak.app.model.User;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.ReportDialogHelper;
import com.dastak.app.util.UiUtils;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * BOUNDARY / CONTEXT (Strategy pattern) - Screen 10: Question Details.
 * Holds an AnswerSort strategy and swaps it at runtime when the user selects a sort chip.
 */
public class QuestionDetailsFragment extends Fragment {
    private final ForumController forumController = ForumController.getInstance();
    private final AuthController authController = AuthController.getInstance();

    private AnswerSort sortStrategy = new AcceptedFirstSort();

    private String questionId;
    private Question question;
    private Student currentStudent;
    private List<Answer> rawAnswers = new ArrayList<>();

    private TextView topicPill;
    private TextView resolvedBadge;
    private TextView titleText;
    private TextView detailsText;
    private TextView authorAvatar;
    private TextView authorMeta;
    private TextView answersCount;
    private ProgressBar progress;
    private View errorBox;
    private TextView errorText;
    private TextView emptyText;
    private EditText answerInput;
    private AnswerAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_question_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        questionId = getArguments() == null ? null : getArguments().getString(NavArgs.QUESTION_ID);

        topicPill = view.findViewById(R.id.tv_topic);
        resolvedBadge = view.findViewById(R.id.tv_resolved);
        titleText = view.findViewById(R.id.tv_title);
        detailsText = view.findViewById(R.id.tv_details);
        authorAvatar = view.findViewById(R.id.tv_author_avatar);
        authorMeta = view.findViewById(R.id.tv_author_meta);
        answersCount = view.findViewById(R.id.tv_answers_count);
        progress = view.findViewById(R.id.progress);
        errorBox = view.findViewById(R.id.error_box);
        errorText = view.findViewById(R.id.tv_error);
        emptyText = view.findViewById(R.id.tv_empty);
        answerInput = view.findViewById(R.id.et_answer);

        adapter = new AnswerAdapter(new AnswerAdapter.Listener() {
            @Override
            public void onUpvote(Answer answer) {
                upvoteAnswer(answer);
            }

            @Override
            public void onAccept(Answer answer) {
                acceptAnswer(answer);
            }

            @Override
            public void onReport(Answer answer) {
                ReportDialogHelper.show(getChildFragmentManager(), "ANSWER", answer.getAnswerId(),
                        answer.getAuthorName() + ": " + answer.getText(), reportCallback());
            }

            @Override
            public void onAuthorClick(Answer answer) {
                openStudentProfile(answer.getAuthorId());
            }
        });
        RecyclerView list = view.findViewById(R.id.answers_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        ChipGroup sortGroup = view.findViewById(R.id.chip_sort);
        sortGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_sort_upvotes) sortStrategy = new MostUpvotedSort();
            else if (id == R.id.chip_sort_newest) sortStrategy = new NewestSort();
            else sortStrategy = new AcceptedFirstSort();
            renderSortedAnswers();
        });

        view.findViewById(R.id.btn_back).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        view.findViewById(R.id.author_row).setOnClickListener(v -> {
            if (question != null) openStudentProfile(question.getAuthorId());
        });
        view.findViewById(R.id.btn_retry).setOnClickListener(v -> loadAll());
        view.findViewById(R.id.btn_send).setOnClickListener(v -> postAnswer());
        view.findViewById(R.id.btn_report_question).setOnClickListener(v -> {
            if (question == null) return;
            ReportDialogHelper.show(getChildFragmentManager(), "QUESTION", question.getQuestionId(),
                    question.getAuthorName() + ": " + question.getTitle(), reportCallback());
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        authController.loadCurrentUser(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!isAdded()) return;
                if (user instanceof Student) currentStudent = (Student) user;
                loadAll();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                loadAll();
            }
        });
    }

    private void loadAll() {
        if (questionId == null) return;
        progress.setVisibility(View.VISIBLE);
        errorBox.setVisibility(View.GONE);

        forumController.getQuestion(questionId, new Callback<Question>() {
            @Override
            public void onSuccess(Question q) {
                if (!isAdded()) return;
                question = q;
                bindQuestion();
                loadAnswers();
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

    private void loadAnswers() {
        forumController.getAnswers(questionId, new Callback<List<Answer>>() {
            @Override
            public void onSuccess(List<Answer> result) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                rawAnswers = result;
                renderSortedAnswers();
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

    private void bindQuestion() {
        String myUid = currentStudent == null ? null : currentStudent.getUserId();
        boolean isAuthor = myUid != null && myUid.equals(question.getAuthorId());
        adapter.setContextUser(myUid, isAuthor);

        topicPill.setText(Topics.topicLabel(question.getPrimaryTopic()));
        resolvedBadge.setVisibility(question.isResolved() ? View.VISIBLE : View.GONE);
        titleText.setText(question.getTitle());
        detailsText.setText(question.getDetails().isEmpty() ? "No additional details." : question.getDetails());
        detailsText.setVisibility(question.getDetails().isEmpty() ? View.GONE : View.VISIBLE);
        authorAvatar.setText(UiUtils.initials(question.getAuthorName()));
        String authorName = isAuthor ? "You" : question.getAuthorName();
        authorMeta.setText(authorName + " \u00b7 " + UiUtils.timeAgo(question.getCreatedAt()));
        long count = question.getAnswerCount();
        answersCount.setText(count + (count == 1 ? " answer" : " answers"));
    }

    private void renderSortedAnswers() {
        List<Answer> sorted = sortStrategy.sort(rawAnswers);
        adapter.submit(sorted);
        emptyText.setVisibility(sorted.isEmpty() ? View.VISIBLE : View.GONE);
        long displayCount = Math.max(sorted.size(), question == null ? 0 : question.getAnswerCount());
        answersCount.setText(displayCount + (displayCount == 1 ? " answer" : " answers"));
    }

    private boolean ensureVerified(String actionLabel) {
        if (currentStudent != null && currentStudent.getState().canAnswer()) return true;
        String msg = currentStudent != null
                ? currentStudent.getState().message()
                : "Only verified students can " + actionLabel + ".";
        VerificationPromptHelper.show(requireContext(), msg);
        return false;
    }

    private void postAnswer() {
        if (!ensureVerified("post answers")) return;
        final String text = answerInput.getText() == null ? "" : answerInput.getText().toString().trim();
        if (text.isEmpty()) {
            UiUtils.toast(getContext(), "Write an answer first.");
            return;
        }
        answerInput.setText("");
        forumController.postAnswer(questionId, text, new Callback<Answer>() {
            @Override
            public void onSuccess(Answer result) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), "Answer posted.");
                loadAll();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                answerInput.setText(text);
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private void upvoteAnswer(Answer answer) {
        if (!ensureVerified("upvote answers")) return;
        if (currentStudent != null && answer.isUpvotedBy(currentStudent.getUserId())) {
            UiUtils.toast(getContext(), "You already upvoted this answer.");
            return;
        }
        forumController.upvoteAnswer(answer.getAnswerId(), new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (!isAdded()) return;
                loadAnswers();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private void acceptAnswer(Answer answer) {
        if (!ensureVerified("accept answers")) return;
        forumController.acceptAnswer(questionId, answer.getAnswerId(), new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), "Answer marked as accepted.");
                loadAll();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private void openStudentProfile(String authorId) {
        if (authorId == null || authorId.trim().isEmpty()) return;
        Bundle args = new Bundle();
        args.putString(NavArgs.USER_ID, authorId);
        NavHostFragment.findNavController(this).navigate(R.id.studentProfileFragment, args);
    }

    private Callback<Void> reportCallback() {
        return new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), "Report sent. Thank you.");
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        };
    }
}
