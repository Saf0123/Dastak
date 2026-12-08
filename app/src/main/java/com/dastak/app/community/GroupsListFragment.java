package com.dastak.app.community;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Group;
import com.dastak.app.util.Callback;
import com.dastak.app.util.CurrentUser;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/** Screen 1: Groups List (GroupScreen.showGroups, GroupScreen.joinGroupAction). */
public class GroupsListFragment extends Fragment {
    private final CommunityController controller = CommunityController.getInstance();

    private GroupAdapter myAdapter;
    private GroupAdapter discoverAdapter;
    private ChipGroup chipGroup;
    private TextView myEmpty;
    private TextView discoverEmpty;
    private ProgressBar progress;

    private List<Group> allGroups = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_groups_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        chipGroup = view.findViewById(R.id.chip_group);
        myEmpty = view.findViewById(R.id.tv_my_empty);
        discoverEmpty = view.findViewById(R.id.tv_discover_empty);
        progress = view.findViewById(R.id.progress);

        GroupAdapter.Listener listener = new GroupAdapter.Listener() {
            @Override
            public void onOpen(Group group) {
                Bundle args = new Bundle();
                args.putString(NavArgs.GROUP_ID, group.id);
                NavHostFragment.findNavController(GroupsListFragment.this)
                        .navigate(R.id.groupDetailsFragment, args);
            }

            @Override
            public void onJoin(Group group) {
                joinGroupAction(group);
            }
        };
        myAdapter = new GroupAdapter(false, listener);
        discoverAdapter = new GroupAdapter(true, listener);

        RecyclerView myList = view.findViewById(R.id.my_groups_list);
        myList.setLayoutManager(new LinearLayoutManager(requireContext()));
        myList.setAdapter(myAdapter);
        RecyclerView discoverList = view.findViewById(R.id.discover_list);
        discoverList.setLayoutManager(new LinearLayoutManager(requireContext()));
        discoverList.setAdapter(discoverAdapter);

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> showGroups(allGroups));

        view.findViewById(R.id.find_students_card).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.studentSearchFragment));
    }

    @Override
    public void onStart() {
        super.onStart();
        loadGroups();
    }

    private void loadGroups() {
        progress.setVisibility(View.VISIBLE);
        controller.getGroups(null, new Callback<List<Group>>() {
            @Override
            public void onSuccess(List<Group> result) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                allGroups = result;
                showGroups(result);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private String selectedType() {
        int id = chipGroup.getCheckedChipId();
        if (id == R.id.chip_city) return Group.TYPE_CITY;
        if (id == R.id.chip_university) return Group.TYPE_UNIVERSITY;
        if (id == R.id.chip_interest) return Group.TYPE_INTEREST;
        return null;
    }

    /** Fills "My groups" and "Discover", applying the chip filter. */
    public void showGroups(List<Group> groups) {
        String uid = CurrentUser.uid();
        String type = selectedType();
        List<Group> mine = new ArrayList<>();
        List<Group> discover = new ArrayList<>();
        for (Group g : groups) {
            if (type != null && !type.equals(g.type)) continue;
            if (g.isMember(uid)) mine.add(g);
            else discover.add(g);
        }
        myAdapter.submit(mine);
        discoverAdapter.submit(discover);
        myEmpty.setVisibility(mine.isEmpty() ? View.VISIBLE : View.GONE);
        discoverEmpty.setVisibility(discover.isEmpty() ? View.VISIBLE : View.GONE);
    }

    public void joinGroupAction(Group group) {
        controller.joinGroup(group.id, new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), "Joined " + group.name);
                loadGroups();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        });
    }
}
