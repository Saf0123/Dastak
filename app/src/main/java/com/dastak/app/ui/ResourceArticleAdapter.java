package com.dastak.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.controller.ResourceController;
import com.dastak.app.model.ResourceArticle;
import com.dastak.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

/** ADAPTER - renders ResourceArticle cards with review date and >12 month outdated warning. */
public class ResourceArticleAdapter extends RecyclerView.Adapter<ResourceArticleAdapter.VH> {
    public interface Listener {
        void onOpen(ResourceArticle article);
    }

    private final List<ResourceArticle> items = new ArrayList<>();
    private final Listener listener;

    public ResourceArticleAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<ResourceArticle> articles) {
        items.clear();
        if (articles != null) items.addAll(articles);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_resource_article, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final ResourceArticle a = items.get(position);
        h.title.setText(a.getTitle());
        h.summary.setText(a.getSummary());
        h.reviewed.setText("Reviewed " + UiUtils.monthYear(a.getLastReviewed()));
        boolean outdated = ResourceController.articleReviewMonths(a.getLastReviewed()) > 12;
        h.outdated.setVisibility(outdated ? View.VISIBLE : View.GONE);
        h.itemView.setOnClickListener(v -> listener.onOpen(a));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView summary;
        final TextView reviewed;
        final TextView outdated;

        VH(@NonNull View v) {
            super(v);
            title = v.findViewById(R.id.tv_title);
            summary = v.findViewById(R.id.tv_summary);
            reviewed = v.findViewById(R.id.tv_reviewed);
            outdated = v.findViewById(R.id.tv_outdated);
        }
    }
}
