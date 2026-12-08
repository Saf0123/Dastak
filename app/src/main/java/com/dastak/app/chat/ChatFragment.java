package com.dastak.app.chat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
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
import com.dastak.app.util.CurrentUser;
import com.dastak.app.util.NavArgs;
import com.dastak.app.util.UiUtils;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

/**
 * Screen 6: one Chat screen for both group and one-to-one chat.
 * Arguments: convType ("group" or "direct"), convId, title, subtitle (see NavArgs.chat).
 */
public class ChatFragment extends Fragment {
    private final ChatController controller = new ChatController();

    private String convType;
    private String convId;
    private String title;
    private String subtitle;

    private MessageAdapter adapter;
    private RecyclerView list;
    private EditText input;
    private TextView empty;
    private ListenerRegistration registration;

    /** Used by the Student Profile screen's Message button (ChatScreen.startDirectChat). */
    public static void startDirectChat(final Fragment from, final String otherUid, final String otherName) {
        new ChatController().startDirectConversation(otherUid, otherName, new Callback<String>() {
            @Override
            public void onSuccess(String chatId) {
                if (!from.isAdded()) return;
                NavHostFragment.findNavController(from).navigate(R.id.chatFragment,
                        NavArgs.chat(Conversation.TYPE_DIRECT, chatId, otherName, "Verified student"));
            }

            @Override
            public void onError(String message) {
                if (!from.isAdded()) return;
                UiUtils.toast(from.getContext(), message);
            }
        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            convType = args.getString(NavArgs.CONV_TYPE);
            convId = args.getString(NavArgs.CONV_ID);
            title = args.getString(NavArgs.TITLE);
            subtitle = args.getString(NavArgs.SUBTITLE);
        }
        boolean group = Conversation.TYPE_GROUP.equals(convType);

        ((TextView) view.findViewById(R.id.tv_chat_title)).setText(title);
        ((TextView) view.findViewById(R.id.tv_chat_subtitle)).setText(subtitle);
        ImageView icon = view.findViewById(R.id.iv_chat_icon);
        TextView initials = view.findViewById(R.id.tv_chat_initials);
        if (group) {
            icon.setVisibility(View.VISIBLE);
            initials.setVisibility(View.GONE);
        } else {
            icon.setVisibility(View.GONE);
            initials.setVisibility(View.VISIBLE);
            initials.setText(UiUtils.initials(title));
        }

        empty = view.findViewById(R.id.tv_empty);
        input = view.findViewById(R.id.et_message);

        adapter = new MessageAdapter(CurrentUser.uid(), group, this::reportMessage);
        list = view.findViewById(R.id.messages_list);
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(true);
        list.setLayoutManager(lm);
        list.setAdapter(adapter);

        view.findViewById(R.id.btn_back).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        view.findViewById(R.id.btn_send).setOnClickListener(v -> sendMessageAction());
    }

    @Override
    public void onStart() {
        super.onStart();
        if (convType == null || convId == null) return;
        registration = controller.getMessages(convType, convId, new ChatController.MessagesListener() {
            @Override
            public void onMessages(List<Message> messages) {
                if (!isAdded()) return;
                showMessages(messages);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                UiUtils.toast(getContext(), message);
            }
        });
        controller.markRead(convType, convId);
    }

    @Override
    public void onStop() {
        super.onStop();
        if (registration != null) {
            registration.remove(); // stop listening when the screen is not visible
            registration = null;
        }
        if (convType != null && convId != null) controller.markRead(convType, convId);
    }

    public void showMessages(List<Message> messages) {
        adapter.submit(messages);
        empty.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
        if (!messages.isEmpty()) list.scrollToPosition(messages.size() - 1);
    }

    public void sendMessageAction() {
        final String text = input.getText().toString();
        if (text.trim().isEmpty()) return;
        input.setText("");
        controller.sendMessage(convType, convId, text, new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                // The live listener shows the new message.
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                input.setText(text); // give the text back so it is not lost
                UiUtils.toast(getContext(), message);
            }
        });
    }

    /**
     * Long-press on a message opens the Report message bottom sheet (mockup: Chat, report message).
     * TODO: when Member A pushes the shared Report Dialog, call that instead of ReportMessageSheet.
     */
    public void reportMessage(final Message m) {
        String quoted = (m.senderName == null ? "" : m.senderName + ": ") + m.text;
        ReportMessageSheet.newInstance(quoted, reason ->
                controller.submitMessageReport(convType, convId, m.id, reason, new Callback<Void>() {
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
                })).show(getChildFragmentManager(), "report");
    }
}
