package com.dastak.app.state;

import com.dastak.app.ui.VerificationMethodActivity;
import com.dastak.app.ui.VerificationStatusActivity;

/** STATE - defines permissions, messages, and UI presentation state for an account. */
public interface AccountState {
    boolean canBrowse();

    boolean canJoinGroup();

    boolean canSendMessage();

    boolean canPostQuestion();

    boolean canAnswer();

    boolean canReport();

    String message();

    default boolean showsPending() { return false; }

    default boolean showsVerified() { return false; }

    default boolean showsRejected() { return false; }

    default String statusTitle() { return "Verify your account"; }

    default String statusBody() { return "Only verified students can chat, search and post questions."; }

    default String actionLabel() { return "Verify now"; }

    default String profileBadge(boolean isOwn) {
        return isOwn ? "Not verified - tap to verify" : "Not verified";
    }

    default Class<?> nextAction() {
        return VerificationMethodActivity.class;
    }

    static Class<?> statusScreen() {
        return VerificationStatusActivity.class;
    }
}
