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
}
