package com.dastak.app.ui;

import android.content.Context;
import android.content.Intent;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Shared prompt directing unverified students to VerificationMethodActivity. */
public final class VerificationPromptHelper {
    private VerificationPromptHelper() { }

    public static void show(Context context, String message) {
        if (context == null) return;
        new MaterialAlertDialogBuilder(context)
                .setTitle("Verification required")
                .setMessage(message == null || message.isEmpty()
                        ? "Verify your student account to post questions, answer, or vote."
                        : message)
                .setNegativeButton("Not now", null)
                .setPositiveButton("Verify now", (d, w) ->
                        context.startActivity(new Intent(context, VerificationMethodActivity.class)))
                .show();
    }
}
