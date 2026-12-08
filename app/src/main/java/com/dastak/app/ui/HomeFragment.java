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

import com.dastak.app.R;
import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.FragmentHomeBinding;
import com.dastak.app.model.Student;
import com.dastak.app.model.User;
import com.dastak.app.util.UiUtils;

/** BOUNDARY - Student Home tab with verification status card and avatar link to Profile. */
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private final AuthController authController = AuthController.getInstance();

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

        binding.avatarButton.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ProfileActivity.class)));

        binding.groupsButton.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.groupsListFragment));

        binding.chatsButton.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.chatListFragment));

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
                binding.greeting.setText("Hello, " + user.getFullName());
                binding.avatarButton.setText(UiUtils.initials(user.getFullName()));
                if (user instanceof Student) bindStudent((Student) user);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private void bindStudent(Student s) {
        binding.statusText.setText(s.getUniversityName() + " \u00b7 " + s.getVerificationStatus().name());
        if (s.isVerified()) {
            binding.verifyCard.setVisibility(View.GONE);
            return;
        }
        binding.verifyCard.setVisibility(View.VISIBLE);
        final Class<?> target;
        switch (s.getVerificationStatus()) {
            case PENDING:
                binding.verifyTitle.setText("Verification under review");
                binding.verifyBody.setText("An admin is reviewing your student ID.");
                binding.verifyButton.setText("View status");
                target = VerificationStatusActivity.class;
                break;
            case REJECTED:
                binding.verifyTitle.setText("Verification rejected");
                binding.verifyBody.setText("See why and try again.");
                binding.verifyButton.setText("View details");
                target = VerificationStatusActivity.class;
                break;
            default:
                binding.verifyTitle.setText("Verify your account");
                binding.verifyBody.setText("Only verified students can chat, search and post questions.");
                binding.verifyButton.setText("Verify now");
                target = VerificationMethodActivity.class;
        }
        binding.verifyButton.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), target)));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
