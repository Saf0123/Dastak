package com.dastak.app.chat;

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
import com.dastak.app.model.Conversation;
import com.dastak.app.util.Callback;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;

import java.util.List;

/** Screen 5: Chat List (ChatScreen.showConversationList, ChatController.getConversations). */
public class ChatListFragment extends Fragment {
    private final ChatController controller = new ChatController();

    private ConversationAdapter adapter;
    private TextView empty;
    private ProgressBar progress;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chat_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        empty = view.findViewById(R.id.tv_empty);
        progress = view.findViewById(R.id.progress);

        adapter = new ConversationAdapter(c -> {
            String subtitle = c.isGroup() ? "Group chat" : "Verified student";
            NavHostFragment.findNavController(this)
                    .navigate(R.id.chatFragment, NavArgs.chat(c.type, c.id, c.title, subtitle));
        });
        RecyclerView list = view.findViewById(R.id.conversation_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        // The + button starts a new one-to-one chat by finding a student first.
        view.findViewById(R.id.fab_new_chat).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.studentSearchFragment));
    }

    @Override
    public void onStart() {
        super.onStart();
        progress.setVisibility(View.VISIBLE);
        controller.getConversations(new Callback<List<Conversation>>() {
            @Override
            public void onSuccess(List<Conversation> result) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                showConversationList(result);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                UiUtils.toast(getContext(), message);
            }
        });
    }

    public void showConversationList(List<Conversation> conversations) {
        adapter.submit(conversations);
        empty.setVisibility(conversations.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
