package com.dastak.app.state;

/** STATE - defines permissions and user-facing restriction messages for a student's account state. */
public interface AccountState {
    boolean canBrowse();

    boolean canJoinGroup();

    boolean canSendMessage();

    boolean canPostQuestion();

    boolean canAnswer();

    boolean canReport();

    String message();
}
