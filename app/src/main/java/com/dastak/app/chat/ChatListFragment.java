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
import com.dastak.app.model.Message;
import com.dastak.app.util.Callback;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

/** Screen 5: Chat List (ChatScreen.showConversationList, ChatController.getConversations). */
public class ChatListFragment extends Fragment implements MessageObserver {
    private final ChatController controller = ChatController.getInstance();

    private ConversationAdapter adapter;
    private TextView empty;
    private ProgressBar progress;
    private final List<ConversationSubject> attachedSubjects = new ArrayList<>();
    private long latestKnownMessageTime = 0L;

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
        loadConversations(true);
    }

    @Override
    public void onStop() {
        super.onStop();
        detachAll();
    }

    private void loadConversations(final boolean showSpinner) {
        if (showSpinner) progress.setVisibility(View.VISIBLE);
        controller.getConversations(new Callback<List<Conversation>>() {
            @Override
            public void onSuccess(List<Conversation> result) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                for (Conversation c : result) {
                    if (c.lastTime > latestKnownMessageTime) latestKnownMessageTime = c.lastTime;
                }
                showConversationList(result);
                attachToConversations(result);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                UiUtils.toast(getContext(), message);
            }
        });
    }

    private void attachToConversations(List<Conversation> conversations) {
        detachAll();
        for (Conversation c : conversations) {
            ConversationSubject s = ConversationRegistry.getInstance().get(c.type, c.id);
            s.attach(this);
            attachedSubjects.add(s);
        }
    }

    private void detachAll() {
        for (ConversationSubject s : attachedSubjects) {
            s.detach(this);
        }
        attachedSubjects.clear();
    }

    @Override
    public void onMessagesChanged(List<Message> messages) {
        if (!isAdded() || messages == null || messages.isEmpty()) return;
        Message latest = messages.get(messages.size() - 1);
        if (latest.timestamp > latestKnownMessageTime) {
            latestKnownMessageTime = latest.timestamp;
            loadConversations(false);
        }
    }

    @Override
    public void onError(String message) {
        if (!isAdded()) return;
        UiUtils.toast(getContext(), message);
    }

    public void showConversationList(List<Conversation> conversations) {
        adapter.submit(conversations);
        empty.setVisibility(conversations.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
