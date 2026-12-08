package com.dastak.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.VerificationRequest;
import com.dastak.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

/** ADAPTER - renders pending VerificationRequest cards in the admin queue. */
public class VerificationRequestAdapter extends RecyclerView.Adapter<VerificationRequestAdapter.VH> {
    public interface Listener {
        void onOpen(VerificationRequest request);
    }

    private final List<VerificationRequest> items = new ArrayList<>();
    private final Listener listener;

    public VerificationRequestAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<VerificationRequest> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_verification_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final VerificationRequest req = items.get(position);
        h.studentName.setText(req.getStudentName());
        h.university.setText(req.getUniversityName().isEmpty() ? "University not listed" : req.getUniversityName());
        String email = req.getEmail().isEmpty() ? "Student ID upload" : req.getEmail();
        h.meta.setText(email + " \u00b7 " + UiUtils.timeAgo(req.getSubmittedAt()));
        h.statusPill.setText(req.getStatus().name());
        h.itemView.setOnClickListener(v -> listener.onOpen(req));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView studentName;
        final TextView university;
        final TextView meta;
        final TextView statusPill;

        VH(@NonNull View v) {
            super(v);
            studentName = v.findViewById(R.id.studentNameText);
            university = v.findViewById(R.id.universityText);
            meta = v.findViewById(R.id.metaText);
            statusPill = v.findViewById(R.id.statusPill);
        }
    }
}
