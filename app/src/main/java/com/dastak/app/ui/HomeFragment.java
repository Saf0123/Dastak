package com.dastak.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.dastak.app.R;
import com.dastak.app.community.CommunityController;
import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ForumController;
import com.dastak.app.databinding.FragmentHomeBinding;
import com.dastak.app.model.Group;
import com.dastak.app.model.Question;
import com.dastak.app.model.Student;
import com.dastak.app.model.Topics;
import com.dastak.app.model.User;
import com.dastak.app.state.AccountState;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

/** BOUNDARY - Student Home tab with quick actions, groups, recent questions, and verification card. */
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private final AuthController authController = AuthController.getInstance();
    private final ForumController forumController = ForumController.getInstance();
    private final CommunityController communityController = CommunityController.getInstance();

    private QuestionAdapter questionAdapter;
    private Student currentStudent;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        questionAdapter = new QuestionAdapter(q -> {
            Bundle args = new Bundle();
            args.putString(NavArgs.QUESTION_ID, q.getQuestionId());
            NavHostFragment.findNavController(this).navigate(R.id.questionDetailsFragment, args);
        });
        binding.recentQuestionsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recentQuestionsList.setAdapter(questionAdapter);

        binding.avatarButton.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ProfileActivity.class)));

        binding.cardFindStudents.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.studentSearchFragment));

        binding.cardAskQuestion.setOnClickListener(v -> {
            if (currentStudent != null && !currentStudent.getState().canPostQuestion()) {
                VerificationPromptHelper.show(requireContext(), currentStudent.getState().message());
                return;
            }
            NavHostFragment.findNavController(this).navigate(R.id.askQuestionFragment);
        });

        binding.cardResources.setOnClickListener(v ->
                openTab(R.id.resourceHubFragment));

        binding.btnSeeAllGroups.setOnClickListener(v ->
                openTab(R.id.groupsListFragment));

        binding.btnSeeAllQuestions.setOnClickListener(v ->
                openTab(R.id.questionsListFragment));

        binding.logoutButton.setOnClickListener(v -> {
            authController.logout();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finish();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        authController.loadCurrentUser(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!isAdded() || binding == null) return;
                String first = user.getFullName() == null ? "" : user.getFullName().split("\\s+")[0];
                binding.greeting.setText("Hello, " + (first.isEmpty() ? user.getFullName() : first));
                binding.avatarButton.setText(UiUtils.initials(user.getFullName()));
                questionAdapter.setCurrentUid(user.getUserId());
                if (user instanceof Student) {
                    currentStudent = (Student) user;
                    bindStudent(currentStudent);
                    loadMyGroups(currentStudent.getUserId());
                    loadRecentQuestions(currentStudent.getCountry());
                } else {
                    loadRecentQuestions("");
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private void bindStudent(Student s) {
        binding.statusText.setText(s.getUniversityName() + " \u00b7 " + s.getCity());
        final AccountState state = s.getState();
        if (state.showsVerified()) {
            binding.verifiedPill.setVisibility(View.VISIBLE);
            binding.verifyCard.setVisibility(View.GONE);
            return;
        }
        binding.verifiedPill.setVisibility(View.GONE);
        binding.verifyCard.setVisibility(View.VISIBLE);
        binding.verifyTitle.setText(state.statusTitle());
        binding.verifyBody.setText(state.statusBody());
        binding.verifyButton.setText(state.actionLabel());
        final Class<?> target = state.nextAction();
        binding.verifyButton.setVisibility(target == null ? View.GONE : View.VISIBLE);
        binding.verifyButton.setOnClickListener(v -> {
            if (target != null) startActivity(new Intent(requireContext(), target));
        });
    }

    private void loadMyGroups(final String uid) {
        communityController.getGroups(null, new com.dastak.app.util.Callback<List<Group>>() {
            @Override
            public void onSuccess(List<Group> result) {
                if (!isAdded() || binding == null) return;
                List<Group> mine = new ArrayList<>();
                for (Group g : result) {
                    if (g.isMember(uid)) mine.add(g);
                }
                if (mine.isEmpty()) {
                    binding.groupsRow.setVisibility(View.GONE);
                    binding.tvNoGroups.setVisibility(View.VISIBLE);
                    return;
                }
                binding.tvNoGroups.setVisibility(View.GONE);
                binding.groupsRow.setVisibility(View.VISIBLE);

                final Group g1 = mine.get(0);
                binding.groupTitle1.setText(g1.name);
                binding.groupMeta1.setText(g1.typeLabel() + " \u00b7 " + g1.memberCount);
                binding.groupCard1.setOnClickListener(v -> openGroup(g1));

                if (mine.size() > 1) {
                    final Group g2 = mine.get(1);
                    binding.groupCard2.setVisibility(View.VISIBLE);
                    binding.groupTitle2.setText(g2.name);
                    binding.groupMeta2.setText(g2.typeLabel() + " \u00b7 " + g2.memberCount);
                    binding.groupCard2.setOnClickListener(v -> openGroup(g2));
                } else {
                    binding.groupCard2.setVisibility(View.INVISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                binding.groupsRow.setVisibility(View.GONE);
                binding.tvNoGroups.setVisibility(View.VISIBLE);
            }
        });
    }

    private void openTab(int tabId) {
        BottomNavigationView nav = requireActivity().findViewById(R.id.bottom_nav);
        if (nav != null) {
            nav.setSelectedItemId(tabId);
        } else {
            NavHostFragment.findNavController(this).navigate(tabId);
        }
    }

    private void openGroup(Group g) {
        Bundle args = new Bundle();
        args.putString(NavArgs.GROUP_ID, g.id);
        NavHostFragment.findNavController(this).navigate(R.id.groupDetailsFragment, args);
    }

    private void loadRecentQuestions(String country) {
        binding.questionsProgress.setVisibility(View.VISIBLE);
        binding.tvNoQuestions.setVisibility(View.GONE);
        forumController.searchQuestions("", Topics.ALL, country, new Callback<List<Question>>() {
            @Override
            public void onSuccess(List<Question> result) {
                if (!isAdded() || binding == null) return;
                binding.questionsProgress.setVisibility(View.GONE);
                List<Question> top = result.size() > 3 ? result.subList(0, 3) : result;
                questionAdapter.submit(top);
                binding.tvNoQuestions.setVisibility(top.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                binding.questionsProgress.setVisibility(View.GONE);
                binding.tvNoQuestions.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
