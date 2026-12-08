package com.dastak.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Answer;
import com.dastak.app.util.UiUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/** ADAPTER - renders Answer cards inside Question Details. */
public class AnswerAdapter extends RecyclerView.Adapter<AnswerAdapter.VH> {
    public interface Listener {
        void onUpvote(Answer answer);
        void onAccept(Answer answer);
        void onReport(Answer answer);
        void onAuthorClick(Answer answer);
    }

    private final List<Answer> items = new ArrayList<>();
    private final Listener listener;
    private boolean isQuestionAuthor = false;
    private String currentUid;

    public AnswerAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setContextUser(String currentUid, boolean isQuestionAuthor) {
        this.currentUid = currentUid;
        this.isQuestionAuthor = isQuestionAuthor;
    }

    public void submit(List<Answer> answers) {
        items.clear();
        if (answers != null) items.addAll(answers);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_answer, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Answer a = items.get(position);
        h.avatar.setText(UiUtils.initials(a.getAuthorName()));
        h.author.setText(a.getAuthorName());
        h.verified.setVisibility(a.isAuthorVerified() ? View.VISIBLE : View.GONE);
        h.time.setText(UiUtils.timeAgo(a.getCreatedAt()));
        h.body.setText(a.getText());
        h.upvotes.setText(String.valueOf(a.getUpvotes()));
        boolean upvoted = a.isUpvotedBy(currentUid);
        h.upvoteBtn.setAlpha(upvoted ? 0.7f : 1f);

        h.acceptedBadge.setVisibility(a.isAccepted() ? View.VISIBLE : View.GONE);
        h.acceptBtn.setVisibility(isQuestionAuthor && !a.isAccepted() ? View.VISIBLE : View.GONE);

        View.OnClickListener authorClick = v -> {
            if (a.getAuthorId() != null && !a.getAuthorId().isEmpty()) {
                listener.onAuthorClick(a);
            }
        };
        h.avatar.setOnClickListener(authorClick);
        h.author.setOnClickListener(authorClick);
        h.upvoteBtn.setOnClickListener(v -> listener.onUpvote(a));
        h.acceptBtn.setOnClickListener(v -> listener.onAccept(a));
        h.flagBtn.setOnClickListener(v -> listener.onReport(a));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView avatar;
        final TextView author;
        final ImageView verified;
        final TextView time;
        final ImageButton flagBtn;
        final TextView body;
        final View upvoteBtn;
        final TextView upvotes;
        final View acceptedBadge;
        final MaterialButton acceptBtn;

        VH(@NonNull View v) {
            super(v);
            avatar = v.findViewById(R.id.tv_avatar);
            author = v.findViewById(R.id.tv_author);
            verified = v.findViewById(R.id.iv_verified);
            time = v.findViewById(R.id.tv_time);
            flagBtn = v.findViewById(R.id.btn_flag);
            body = v.findViewById(R.id.tv_body);
            upvoteBtn = v.findViewById(R.id.btn_upvote);
            upvotes = v.findViewById(R.id.tv_upvotes);
            acceptedBadge = v.findViewById(R.id.accepted_badge);
            acceptBtn = v.findViewById(R.id.btn_accept);
        }
    }
}
