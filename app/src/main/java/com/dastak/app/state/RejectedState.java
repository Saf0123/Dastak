package com.dastak.app.state;

/** CONCRETE STATE - student whose verification request was rejected. */
public class RejectedState implements AccountState {
    @Override public boolean canBrowse() { return true; }
    @Override public boolean canJoinGroup() { return false; }
    @Override public boolean canSendMessage() { return false; }
    @Override public boolean canPostQuestion() { return false; }
    @Override public boolean canAnswer() { return false; }
    @Override public boolean canReport() { return false; }

    @Override
    public String message() {
        return "Your verification was rejected. Please resubmit your student ID.";
    }

    @Override public boolean showsRejected() { return true; }
    @Override public String statusTitle() { return "Verification rejected"; }
    @Override public String statusBody() { return "See why and try again."; }
    @Override public String actionLabel() { return "View details"; }
    @Override public String profileBadge(boolean isOwn) { return "Verification rejected"; }
    @Override public Class<?> nextAction() { return AccountState.statusScreen(); }
}
