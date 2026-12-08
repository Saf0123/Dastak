package com.dastak.app.state;

/** CONCRETE STATE - active, verified student with full permissions. */
public class VerifiedState implements AccountState {
    @Override public boolean canBrowse() { return true; }
    @Override public boolean canJoinGroup() { return true; }
    @Override public boolean canSendMessage() { return true; }
    @Override public boolean canPostQuestion() { return true; }
    @Override public boolean canAnswer() { return true; }
    @Override public boolean canReport() { return true; }

    @Override
    public String message() {
        return "";
    }

    @Override public boolean showsVerified() { return true; }
    @Override public String statusTitle() { return "Verified student"; }
    @Override public String statusBody() { return ""; }
    @Override public String actionLabel() { return ""; }
    @Override public String profileBadge(boolean isOwn) { return "Verified student"; }
    @Override public Class<?> nextAction() { return null; }
}
