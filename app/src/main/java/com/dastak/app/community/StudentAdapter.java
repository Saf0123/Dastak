package com.dastak.app.community;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Student;
import com.dastak.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.VH> {

    public interface Listener {
        void onOpen(Student student);
    }

    private final List<Student> items = new ArrayList<>();
    private final Listener listener;

    public StudentAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Student> students) {
        items.clear();
        items.addAll(students);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_result, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Student s = items.get(position);
        h.initials.setText(UiUtils.initials(s.getFullName()));
        h.name.setText(s.getFullName());
        h.subtitle.setText(s.searchSubtitle());
        if (s.getInterests().isEmpty()) {
            h.interest.setVisibility(View.GONE);
        } else {
            h.interest.setVisibility(View.VISIBLE);
            h.interest.setText(s.getInterests().get(0));
        }
        h.itemView.setOnClickListener(v -> listener.onOpen(s));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView initials;
        final TextView name;
        final TextView subtitle;
        final TextView interest;

        VH(@NonNull View v) {
            super(v);
            initials = v.findViewById(R.id.tv_initials);
            name = v.findViewById(R.id.tv_name);
            subtitle = v.findViewById(R.id.tv_subtitle);
            interest = v.findViewById(R.id.tv_interest);
        }
    }
}
