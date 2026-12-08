package com.dastak.app.chat;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.dastak.app.R;
import com.dastak.app.util.UiUtils;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * "Report message" bottom sheet: quoted message, five reasons, Submit report and Cancel.
 * Matches the Part 2 mockup (Chat: report message).
 */
public class ReportMessageSheet extends BottomSheetDialogFragment {

    public interface OnSubmit {
        void onSubmit(String reason);
    }

    private static final String ARG_QUOTED = "quoted";

    private OnSubmit onSubmit;

    public static ReportMessageSheet newInstance(String quotedMessage, OnSubmit onSubmit) {
        ReportMessageSheet sheet = new ReportMessageSheet();
        Bundle args = new Bundle();
        args.putString(ARG_QUOTED, quotedMessage);
        sheet.setArguments(args);
        sheet.onSubmit = onSubmit;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_report_message, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Let our own rounded white background show instead of the default sheet colour.
        if (view.getParent() instanceof View) {
            ((View) view.getParent()).setBackgroundColor(Color.TRANSPARENT);
        }

        TextView quoted = view.findViewById(R.id.tv_quoted);
        quoted.setText(getArguments() == null ? "" : getArguments().getString(ARG_QUOTED, ""));
        final RadioGroup reasons = view.findViewById(R.id.rg_reasons);

        view.findViewById(R.id.btn_cancel_report).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.btn_submit_report).setOnClickListener(v -> {
            String reason = selectedReason(reasons);
            if (reason == null) {
                UiUtils.toast(getContext(), "Choose a reason first");
                return;
            }
            if (onSubmit != null) onSubmit.onSubmit(reason);
            dismiss();
        });
    }

    private static String selectedReason(RadioGroup group) {
        int id = group.getCheckedRadioButtonId();
        if (id == R.id.rb_scam) return "Scam";
        if (id == R.id.rb_harassment) return "Harassment";
        if (id == R.id.rb_spam) return "Spam";
        if (id == R.id.rb_inappropriate) return "Inappropriate content";
        if (id == R.id.rb_other) return "Other";
        return null;
    }
}
