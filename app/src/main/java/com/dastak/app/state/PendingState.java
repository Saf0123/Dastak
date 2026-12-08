package com.dastak.app.state;

/** CONCRETE STATE - student whose ID verification is awaiting admin review. */
public class PendingState implements AccountState {
    @Override public boolean canBrowse() { return true; }
    @Override public boolean canJoinGroup() { return false; }
    @Override public boolean canSendMessage() { return false; }
    @Override public boolean canPostQuestion() { return false; }
    @Override public boolean canAnswer() { return false; }
    @Override public boolean canReport() { return false; }

    @Override
    public String message() {
        return "Your verification is being reviewed.";
    }

    @Override public boolean showsPending() { return true; }
    @Override public String statusTitle() { return "Verification under review"; }
    @Override public String statusBody() { return "An admin is reviewing your student ID."; }
    @Override public String actionLabel() { return "View status"; }
    @Override public String profileBadge(boolean isOwn) { return "Verification pending"; }
    @Override public Class<?> nextAction() { return AccountState.statusScreen(); }
}
