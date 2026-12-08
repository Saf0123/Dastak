package com.dastak.app.community;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.dastak.app.R;
import com.dastak.app.model.Conversation;
import com.dastak.app.model.Group;
import com.dastak.app.util.Callback;
import com.dastak.app.util.CurrentUser;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Screen 2: Group Details (GroupScreen.leaveGroupAction, ChatController.getGroupConversation). */
public class GroupDetailsFragment extends Fragment {
    private final CommunityController controller = CommunityController.getInstance();

    private String groupId;
    private Group group;

    private ImageView icon;
    private TextView name;
    private TextView typeTag;
    private View joinedTag;
    private TextView memberCount;
    private TextView location;
    private TextView country;
    private TextView about;
    private MaterialButton openChat;
    private MaterialButton join;
    private MaterialButton leave;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_group_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        groupId = getArguments() == null ? null : getArguments().getString(NavArgs.GROUP_ID);

        icon = view.findViewById(R.id.iv_group_icon);
        name = view.findViewById(R.id.tv_group_name);
        typeTag = view.findViewById(R.id.tv_type_tag);
        joinedTag = view.findViewById(R.id.tv_joined_tag);
        memberCount = view.findViewById(R.id.tv_member_count);
        location = view.findViewById(R.id.tv_location);
        country = view.findViewById(R.id.tv_country);
        about = view.findViewById(R.id.tv_about);
        openChat = view.findViewById(R.id.btn_open_chat);
        join = view.findViewById(R.id.btn_join);
        leave = view.findViewById(R.id.btn_leave);

        view.findViewById(R.id.btn_back).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        openChat.setOnClickListener(v -> openGroupChat());
        join.setOnClickListener(v -> joinGroupAction());
        leave.setOnClickListener(v -> leaveGroupAction());
    }

    @Override
    public void onStart() {
        super.onStart();
        loadGroup();
    }

    private void loadGroup() {
        if (groupId == null) return;
        controller.getGroup(groupId, new Callback<Group>() {
            @Override
            public void onSuccess(Group result) {
                if (!isAdded()) return;
                group = result;
                showGroup();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private void showGroup() {
        boolean member = group.isMember(CurrentUser.uid());
        icon.setImageResource(GroupAdapter.iconFor(group));
        name.setText(group.name);
        typeTag.setText(group.typeLabel());
        joinedTag.setVisibility(member ? View.VISIBLE : View.GONE);
        memberCount.setText(String.valueOf(group.memberCount));
        location.setText(group.location == null ? "" : group.location);
        country.setText(group.country == null ? "" : group.country);
        about.setText(group.description == null ? "" : group.description);
        openChat.setVisibility(member ? View.VISIBLE : View.GONE);
        leave.setVisibility(member ? View.VISIBLE : View.GONE);
        join.setVisibility(member ? View.GONE : View.VISIBLE);
    }

    private void openGroupChat() {
        if (group == null) return;
        Bundle args = NavArgs.chat(Conversation.TYPE_GROUP, group.id, group.name,
                group.memberCount + " members");
        NavHostFragment.findNavController(this).navigate(R.id.chatFragment, args);
    }

    private void joinGroupAction() {
        controller.joinGroup(groupId, new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), "You joined this group");
                loadGroup();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        });
    }

    public void leaveGroupAction() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Leave group?")
                .setMessage("You will stop seeing this group's chat.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Leave group", (d, w) ->
                        controller.leaveGroup(groupId, new Callback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                if (!isAdded()) return;
                                UiUtils.toast(getContext(), "You left the group");
                                NavHostFragment.findNavController(GroupDetailsFragment.this).navigateUp();
                            }

                            @Override
                            public void onError(String message) {
                                if (!isAdded()) return;
                                UiUtils.toast(getContext(), message);
                            }
                        }))
                .show();
    }
}
