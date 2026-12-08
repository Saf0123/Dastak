package com.dastak.app.state;

import com.dastak.app.model.AccountStatus;
import com.dastak.app.model.VerificationStatus;

/** FACTORY - maps VerificationStatus + AccountStatus to the matching AccountState. */
public final class AccountStates {
    private AccountStates() { }

    public static AccountState from(VerificationStatus verificationStatus, AccountStatus accountStatus) {
        if (accountStatus == AccountStatus.SUSPENDED) {
            return new SuspendedState();
        }
        if (verificationStatus == null) {
            return new UnverifiedState();
        }
        switch (verificationStatus) {
            case VERIFIED:
                return new VerifiedState();
            case PENDING:
                return new PendingState();
            case REJECTED:
                return new RejectedState();
            case UNVERIFIED:
            default:
                return new UnverifiedState();
        }
    }
}
