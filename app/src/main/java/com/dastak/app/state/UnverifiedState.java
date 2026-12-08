package com.dastak.app.state;

/** CONCRETE STATE - active student who has not submitted verification yet. */
public class UnverifiedState implements AccountState {
    @Override public boolean canBrowse() { return true; }
    @Override public boolean canJoinGroup() { return false; }
    @Override public boolean canSendMessage() { return false; }
    @Override public boolean canPostQuestion() { return false; }
    @Override public boolean canAnswer() { return false; }
    @Override public boolean canReport() { return false; }

    @Override
    public String message() {
        return "Verify your student account to unlock this feature.";
    }
}
