package com.dastak.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.model.Report;
import com.dastak.app.model.ReportStatus;
import com.dastak.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

/** ADAPTER - renders reported content cards in the admin moderation queue. */
public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.VH> {
    public interface Listener {
        void onOpen(Report report);
    }

    private final List<Report> items = new ArrayList<>();
    private final Listener listener;

    public ReportAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Report> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_report, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Report r = items.get(position);
        h.targetTypePill.setText(r.getTargetType());
        h.reason.setText(r.getReason().isEmpty() ? "Reported content" : r.getReason());
        h.statusPill.setText(r.getStatus().name());
        h.statusPill.setBackgroundResource(r.getStatus() == ReportStatus.OPEN
                ? R.drawable.bg_pill_amber : R.drawable.bg_pill_tint);

        String preview = r.getContentPreview();
        if (preview.isEmpty()) {
            preview = r.isMessage() ? "Message report (" + r.getTargetId() + ")" : "Target ID: " + r.getTargetId();
        }
        h.preview.setText(preview);
        h.time.setText("Reported " + UiUtils.timeAgo(r.getCreatedAt()));
        h.itemView.setOnClickListener(v -> listener.onOpen(r));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView targetTypePill;
        final TextView reason;
        final TextView statusPill;
        final TextView preview;
        final TextView time;

        VH(@NonNull View v) {
            super(v);
            targetTypePill = v.findViewById(R.id.targetTypePill);
            reason = v.findViewById(R.id.reasonText);
            statusPill = v.findViewById(R.id.statusPill);
            preview = v.findViewById(R.id.previewText);
            time = v.findViewById(R.id.timeText);
        }
    }
}
