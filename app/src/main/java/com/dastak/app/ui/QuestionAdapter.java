package com.dastak.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Question;
import com.dastak.app.model.Topics;
import com.dastak.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

/** ADAPTER - renders Question cards on Home and Q&A list. */
public class QuestionAdapter extends RecyclerView.Adapter<QuestionAdapter.VH> {
    public interface Listener {
        void onOpen(Question question);
    }

    private final List<Question> items = new ArrayList<>();
    private final Listener listener;
    private String currentUid;

    public QuestionAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setCurrentUid(String uid) {
        this.currentUid = uid;
    }

    public void submit(List<Question> questions) {
        items.clear();
        if (questions != null) items.addAll(questions);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_question, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Question q = items.get(position);
        h.title.setText(q.getTitle());
        h.topic.setText(Topics.topicLabel(q.getPrimaryTopic()));
        long n = q.getAnswerCount();
        h.answers.setText(n + (n == 1 ? " answer" : " answers"));
        h.resolved.setVisibility(q.isResolved() ? View.VISIBLE : View.GONE);
        String author = (currentUid != null && currentUid.equals(q.getAuthorId()))
                ? "You" : q.getAuthorName();
        h.meta.setText(author + " \u00b7 " + UiUtils.timeAgo(q.getCreatedAt()));
        h.itemView.setOnClickListener(v -> listener.onOpen(q));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView topic;
        final TextView answers;
        final View resolved;
        final TextView meta;

        VH(@NonNull View v) {
            super(v);
            title = v.findViewById(R.id.tv_title);
            topic = v.findViewById(R.id.tv_topic);
            answers = v.findViewById(R.id.tv_answers);
            resolved = v.findViewById(R.id.resolved_badge);
            meta = v.findViewById(R.id.tv_meta);
        }
    }
}
