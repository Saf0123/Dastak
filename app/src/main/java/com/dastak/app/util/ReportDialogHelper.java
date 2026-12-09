package com.dastak.app.util;

import androidx.fragment.app.FragmentManager;

import com.dastak.app.chat.ReportMessageSheet;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ForumController;

/**
 * Small wrapper around Member B's ReportMessageSheet so Q&A screens can report questions
 * and answers cleanly now and swap to a shared ModerationController dialog later.
 */
public final class ReportDialogHelper {
    private ReportDialogHelper() { }

    public static void show(FragmentManager fm, final String targetType, final String targetId,
                            final String preview, final Callback<Void> cb) {
        ReportMessageSheet.newInstance(preview, reason ->
                ForumController.getInstance().submitReport(targetType, targetId, reason, preview, cb))
                .show(fm, "report_post");
    }
}
