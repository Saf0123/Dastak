package com.dastak.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Topics;

import java.util.ArrayList;
import java.util.List;

/** ADAPTER - renders Resource Hub category cards (2-column grid + full-width Embassy contacts). */
public class ResourceCategoryAdapter extends RecyclerView.Adapter<ResourceCategoryAdapter.VH> {
    public static final class CategoryItem {
        public final String code;
        public final int count;

        public CategoryItem(String code, int count) {
            this.code = code;
            this.count = count;
        }
    }

    public interface Listener {
        void onSelect(CategoryItem item);
    }

    private final List<CategoryItem> items = new ArrayList<>();
    private final Listener listener;

    public ResourceCategoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<CategoryItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    public CategoryItem getItem(int position) {
        return items.get(position);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_resource_category, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final CategoryItem item = items.get(position);
        h.title.setText(Topics.categoryLabel(item.code));
        h.count.setText(item.count + (item.count == 1 ? " guide" : " guides"));
        h.icon.setImageResource(iconFor(item.code));
        h.chevron.setVisibility(Topics.EMBASSY.equals(item.code) ? View.VISIBLE : View.GONE);
        h.itemView.setOnClickListener(v -> listener.onSelect(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private static int iconFor(String code) {
        if (Topics.VISA.equals(code)) return R.drawable.ic_idcard;
        if (Topics.JOBS.equals(code)) return R.drawable.ic_clock;
        if (Topics.SCHOLARSHIPS.equals(code)) return R.drawable.ic_school;
        if (Topics.BANKING.equals(code)) return R.drawable.qa_ic_bank;
        if (Topics.HOUSING.equals(code)) return R.drawable.ic_home;
        if (Topics.HEALTH.equals(code)) return R.drawable.qa_ic_health;
        if (Topics.TRANSPORT.equals(code)) return R.drawable.qa_ic_transport;
        if (Topics.EMBASSY.equals(code)) return R.drawable.qa_ic_phone;
        return R.drawable.ic_book;
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title;
        final TextView count;
        final ImageView chevron;

        VH(@NonNull View v) {
            super(v);
            icon = v.findViewById(R.id.iv_icon);
            title = v.findViewById(R.id.tv_title);
            count = v.findViewById(R.id.tv_count);
            chevron = v.findViewById(R.id.iv_chevron);
        }
    }
}
