package com.dastak.app.state;

/** CONCRETE STATE - suspended account; all browsing and actions are blocked. */
public class SuspendedState implements AccountState {
    @Override public boolean canBrowse() { return false; }
    @Override public boolean canJoinGroup() { return false; }
    @Override public boolean canSendMessage() { return false; }
    @Override public boolean canPostQuestion() { return false; }
    @Override public boolean canAnswer() { return false; }
    @Override public boolean canReport() { return false; }

    @Override
    public String message() {
        return "Your account has been suspended. Please contact support.";
    }

    @Override public String statusTitle() { return "Account suspended"; }
    @Override public String statusBody() { return message(); }
    @Override public String actionLabel() { return ""; }
    @Override public String profileBadge(boolean isOwn) { return "Account suspended"; }
    @Override public Class<?> nextAction() { return null; }
}
