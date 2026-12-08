package com.dastak.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.dastak.app.model.AccountStatus;
import com.dastak.app.model.VerificationStatus;
import com.dastak.app.state.AccountState;
import com.dastak.app.state.AccountStates;
import com.dastak.app.state.PendingState;
import com.dastak.app.state.RejectedState;
import com.dastak.app.state.SuspendedState;
import com.dastak.app.state.UnverifiedState;
import com.dastak.app.state.VerifiedState;

import org.junit.Test;

public class AccountStateTest {

    @Test
    public void verifiedActiveStudent_canPerformAllActions() {
        AccountState state = AccountStates.from(VerificationStatus.VERIFIED, AccountStatus.ACTIVE);
        assertTrue(state instanceof VerifiedState);
        assertTrue(state.canBrowse());
        assertTrue(state.canJoinGroup());
        assertTrue(state.canSendMessage());
        assertTrue(state.canPostQuestion());
        assertTrue(state.canAnswer());
        assertTrue(state.canReport());
        assertEquals("", state.message());
    }

    @Test
    public void unverifiedPendingRejected_canBrowseOnly() {
        AccountState[] restricted = new AccountState[]{
                AccountStates.from(VerificationStatus.UNVERIFIED, AccountStatus.ACTIVE),
                AccountStates.from(VerificationStatus.PENDING, AccountStatus.ACTIVE),
                AccountStates.from(VerificationStatus.REJECTED, AccountStatus.ACTIVE),
                AccountStates.from(null, AccountStatus.ACTIVE)
        };
        assertTrue(restricted[0] instanceof UnverifiedState);
        assertTrue(restricted[1] instanceof PendingState);
        assertTrue(restricted[2] instanceof RejectedState);
        assertTrue(restricted[3] instanceof UnverifiedState);

        for (AccountState s : restricted) {
            assertTrue(s.canBrowse());
            assertFalse(s.canJoinGroup());
            assertFalse(s.canSendMessage());
            assertFalse(s.canPostQuestion());
            assertFalse(s.canAnswer());
            assertFalse(s.canReport());
            assertFalse(s.message().trim().isEmpty());
        }
    }

    @Test
    public void suspendedAccount_winsOverEveryVerificationStatus() {
        for (VerificationStatus vs : VerificationStatus.values()) {
            AccountState state = AccountStates.from(vs, AccountStatus.SUSPENDED);
            assertTrue(state instanceof SuspendedState);
            assertFalse(state.canBrowse());
            assertFalse(state.canJoinGroup());
            assertFalse(state.canSendMessage());
            assertFalse(state.canPostQuestion());
            assertFalse(state.canAnswer());
            assertFalse(state.canReport());
            assertTrue(state.message().toLowerCase().contains("suspended"));
        }
    }
}
