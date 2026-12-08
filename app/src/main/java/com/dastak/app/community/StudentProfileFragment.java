package com.dastak.app.community;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.dastak.app.R;
import com.dastak.app.chat.ChatFragment;
import com.dastak.app.model.Student;
import com.dastak.app.util.Callback;
import com.dastak.app.util.CurrentUser;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

/** Screen 4: another student's profile. E-mail and ID are never loaded or shown. */
public class StudentProfileFragment extends Fragment {
    private final CommunityController controller = CommunityController.getInstance();

    private String userId;
    private Student student;

    private TextView avatar;
    private TextView name;
    private TextView university;
    private TextView degree;
    private TextView livesIn;
    private TextView hometown;
    private ChipGroup interests;
    private MaterialButton message;
    private ProgressBar progress;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_student_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        userId = getArguments() == null ? null : getArguments().getString(NavArgs.USER_ID);

        avatar = view.findViewById(R.id.tv_avatar);
        name = view.findViewById(R.id.tv_name);
        university = view.findViewById(R.id.tv_university);
        degree = view.findViewById(R.id.tv_degree);
        livesIn = view.findViewById(R.id.tv_lives_in);
        hometown = view.findViewById(R.id.tv_hometown);
        interests = view.findViewById(R.id.chip_interests);
        message = view.findViewById(R.id.btn_message);
        progress = view.findViewById(R.id.progress);

        view.findViewById(R.id.btn_back).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        message.setOnClickListener(v -> {
            if (student != null) ChatFragment.startDirectChat(this, student.getUserId(), student.getFullName());
        });

        loadProfile();
    }

    private void loadProfile() {
        if (userId == null) return;
        progress.setVisibility(View.VISIBLE);
        controller.getStudentProfile(userId, new Callback<Student>() {
            @Override
            public void onSuccess(Student result) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                student = result;
                showProfile();
            }

            @Override
            public void onError(String messageText) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                UiUtils.toast(getContext(), messageText);
            }
        });
    }

    private void showProfile() {
        avatar.setText(UiUtils.initials(student.getFullName()));
        name.setText(student.getFullName());
        university.setText(student.getUniversityName());
        degree.setText(student.degreeLine());
        livesIn.setText(student.livesInLine());
        hometown.setText(student.hometownLine());

        interests.removeAllViews();
        for (String interest : student.getInterests()) {
            Chip chip = new Chip(requireContext());
            chip.setText(interest);
            chip.setCheckable(false);
            chip.setClickable(false);
            chip.setChipBackgroundColorResource(R.color.cm_green_light);
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.dastak_green));
            interests.addView(chip);
        }
        // No Message button on your own profile.
        boolean isMe = student.getUserId() != null && student.getUserId().equals(CurrentUser.uid());
        message.setVisibility(isMe ? View.GONE : View.VISIBLE);
    }
}
