package com.dastak.app.community;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Group;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/** Used twice on the Groups screen: "My groups" (chevron) and "Discover" (Join button). */
public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.VH> {

    public interface Listener {
        void onOpen(Group group);

        void onJoin(Group group);
    }

    private final List<Group> items = new ArrayList<>();
    private final boolean discoverMode;
    private final Listener listener;

    public GroupAdapter(boolean discoverMode, Listener listener) {
        this.discoverMode = discoverMode;
        this.listener = listener;
    }

    public void submit(List<Group> groups) {
        items.clear();
        items.addAll(groups);
        notifyDataSetChanged();
    }

    public static int iconFor(Group g) {
        if (Group.TYPE_CITY.equals(g.type)) return R.drawable.cm_ic_location;
        if (Group.TYPE_UNIVERSITY.equals(g.type)) return R.drawable.cm_ic_school;
        return R.drawable.cm_ic_group;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Group g = items.get(position);
        h.icon.setImageResource(iconFor(g));
        h.name.setText(g.name);
        h.type.setText(g.typeLabel());
        h.members.setText(g.memberCount + " members");
        h.chevron.setVisibility(discoverMode ? View.GONE : View.VISIBLE);
        h.join.setVisibility(discoverMode ? View.VISIBLE : View.GONE);
        h.itemView.setOnClickListener(v -> listener.onOpen(g));
        h.join.setOnClickListener(v -> listener.onJoin(g));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView icon;
        final ImageView chevron;
        final TextView name;
        final TextView type;
        final TextView members;
        final MaterialButton join;

        VH(@NonNull View v) {
            super(v);
            icon = v.findViewById(R.id.iv_icon);
            chevron = v.findViewById(R.id.iv_chevron);
            name = v.findViewById(R.id.tv_name);
            type = v.findViewById(R.id.tv_type);
            members = v.findViewById(R.id.tv_members);
            join = v.findViewById(R.id.btn_join);
        }
    }
}
