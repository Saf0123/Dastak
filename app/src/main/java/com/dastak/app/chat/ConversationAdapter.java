package com.dastak.app.chat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Conversation;
import com.dastak.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.VH> {

    public interface Listener {
        void onOpen(Conversation conversation);
    }

    private final List<Conversation> items = new ArrayList<>();
    private final Listener listener;

    public ConversationAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Conversation> conversations) {
        items.clear();
        items.addAll(conversations);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Conversation c = items.get(position);
        h.title.setText(c.title);
        h.lastMessage.setText(c.lastMessage);
        h.time.setText(UiUtils.listTime(c.lastTime));
        h.unread.setVisibility(c.unread ? View.VISIBLE : View.INVISIBLE);
        h.time.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                c.unread ? R.color.dastak_green : R.color.cm_text_muted));
        // Unread chats show the preview in the dark text colour, like the mockup.
        h.lastMessage.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                c.unread ? R.color.dastak_text : R.color.cm_text_muted));
        // No divider under the last row.
        h.divider.setVisibility(position == items.size() - 1 ? View.GONE : View.VISIBLE);

        if (c.isGroup()) {
            h.icon.setVisibility(View.VISIBLE);
            h.icon.setImageResource(R.drawable.cm_ic_group);
            h.initials.setVisibility(View.GONE);
        } else {
            h.icon.setVisibility(View.GONE);
            h.initials.setVisibility(View.VISIBLE);
            h.initials.setText(UiUtils.initials(c.title));
        }
        h.itemView.setOnClickListener(v -> listener.onOpen(c));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView initials;
        final TextView title;
        final TextView lastMessage;
        final TextView time;
        final TextView unread;
        final View divider;

        VH(@NonNull View v) {
            super(v);
            icon = v.findViewById(R.id.iv_icon);
            initials = v.findViewById(R.id.tv_initials);
            title = v.findViewById(R.id.tv_title);
            lastMessage = v.findViewById(R.id.tv_last_message);
            time = v.findViewById(R.id.tv_time);
            unread = v.findViewById(R.id.tv_unread);
            divider = v.findViewById(R.id.divider);
        }
    }
}
