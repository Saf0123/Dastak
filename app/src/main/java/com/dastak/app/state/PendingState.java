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
}
