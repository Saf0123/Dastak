package com.dastak.app.chat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Message;
import com.dastak.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.VH> {
    private static final int TYPE_IN = 0;
    private static final int TYPE_OUT = 1;

    public interface Listener {
        /** Long-press on someone else's message (used for reporting). */
        void onLongPress(Message message);
    }

    private final List<Message> items = new ArrayList<>();
    private final String myUid;
    private final boolean group;
    private final Listener listener;

    public MessageAdapter(String myUid, boolean group, Listener listener) {
        this.myUid = myUid;
        this.group = group;
        this.listener = listener;
    }

    public void submit(List<Message> messages) {
        items.clear();
        items.addAll(messages);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).isMine(myUid) ? TYPE_OUT : TYPE_IN;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == TYPE_OUT ? R.layout.item_message_out : R.layout.item_message_in;
        View v = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Message m = items.get(position);
        boolean mine = m.isMine(myUid);
        h.text.setText(m.text);
        h.time.setText(UiUtils.clock(m.timestamp));

        // Date chip ("Today") above the first message of each day.
        boolean newDay = position == 0
                || !UiUtils.sameDay(items.get(position - 1).timestamp, m.timestamp);
        h.date.setVisibility(newDay && m.timestamp > 0 ? View.VISIBLE : View.GONE);
        if (newDay) h.date.setText(UiUtils.dayLabel(m.timestamp));

        // Sender name only in group chats, in a colour that depends on the sender.
        if (h.sender != null) {
            boolean showName = group && !mine && m.senderName != null;
            h.sender.setVisibility(showName ? View.VISIBLE : View.GONE);
            if (showName) {
                h.sender.setText(m.senderName);
                h.sender.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                        senderColor(m.senderId)));
            }
        }
        h.itemView.setOnLongClickListener(v -> {
            if (!mine && listener != null) {
                listener.onLongPress(m);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** Same sender always gets the same colour (green, amber or blue). */
    private static int senderColor(String senderId) {
        int[] colors = {R.color.dastak_green, R.color.cm_sender_amber, R.color.cm_sender_blue};
        int index = senderId == null ? 0 : Math.abs(senderId.hashCode()) % colors.length;
        return colors[index];
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView date;
        final TextView sender; // null on outgoing bubbles
        final TextView text;
        final TextView time;

        VH(@NonNull View v) {
            super(v);
            date = v.findViewById(R.id.tv_date);
            sender = v.findViewById(R.id.tv_sender);
            text = v.findViewById(R.id.tv_text);
            time = v.findViewById(R.id.tv_time);
        }
    }
}
