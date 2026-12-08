package com.dastak.app.community;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Student;
import com.dastak.app.util.Callback;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

/** Screen 3: Student Search (GroupScreen.submitStudentSearch, GroupScreen.showSearchResults). */
public class StudentSearchFragment extends Fragment {
    private static final String ANY_INTEREST = "Any interest";
    // Keep this list in sync with the interests A offers on Register / Edit Profile.
    private static final String[] INTERESTS = {ANY_INTEREST, "Cricket", "Hiking", "Food",
            "Study", "Football", "Music", "Photography", "Gaming", "Travel"};

    private final CommunityController controller = CommunityController.getInstance();

    private TextInputEditText hometown;
    private TextInputEditText city;
    private MaterialAutoCompleteTextView interest;
    private TextView count;
    private ProgressBar progress;
    private StudentAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_student_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        hometown = view.findViewById(R.id.et_hometown);
        city = view.findViewById(R.id.et_city);
        interest = view.findViewById(R.id.dd_interest);
        count = view.findViewById(R.id.tv_count);
        progress = view.findViewById(R.id.progress);

        interest.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, INTERESTS));

        adapter = new StudentAdapter(student -> {
            Bundle args = new Bundle();
            args.putString(NavArgs.USER_ID, student.getUserId());
            NavHostFragment.findNavController(this).navigate(R.id.studentProfileFragment, args);
        });
        RecyclerView list = view.findViewById(R.id.results_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        view.findViewById(R.id.btn_back).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        view.findViewById(R.id.btn_search).setOnClickListener(v -> submitStudentSearch());
    }

    public void submitStudentSearch() {
        String h = text(hometown);
        String c = text(city);
        String i = interest.getText() == null ? "" : interest.getText().toString().trim();
        if (ANY_INTEREST.equals(i)) i = "";

        progress.setVisibility(View.VISIBLE);
        controller.searchStudents(h, c, i, new Callback<List<Student>>() {
            @Override
            public void onSuccess(List<Student> result) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                showSearchResults(result);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                UiUtils.toast(getContext(), message);
            }
        });
    }

    public void showSearchResults(List<Student> students) {
        adapter.submit(students);
        count.setVisibility(View.VISIBLE);
        count.setText(students.isEmpty()
                ? "No students found. Try fewer filters."
                : students.size() + (students.size() == 1 ? " student found" : " students found"));
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
