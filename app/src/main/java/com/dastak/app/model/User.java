package com.dastak.app.model;

import com.dastak.app.state.AccountState;
import com.dastak.app.state.AccountStates;

import java.util.Date;

/**
 * ENTITY (abstract) - base class of every account holder.
 *
 * Note for the report: the passwordHash attribute and the authenticate() and
 * changePassword() methods of the class diagram are handled by Firebase Authentication,
 * so passwords are never stored in the app or in Firestore.
 */
public abstract class User {
    private final String userId;
    private final String fullName;
    private final String email;
    private final AccountStatus accountStatus;
    private final Date createdAt;

    protected User(String userId, String fullName, String email,
                   AccountStatus accountStatus, Date createdAt) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.accountStatus = accountStatus;
        this.createdAt = createdAt;
    }

    public String getUserId() { return userId; }
    public String getFullName() { return fullName; }
    /** Only known for the signed-in user (e-mails are never stored in the public user document). */
    public String getEmail() { return email; }
    public AccountStatus getAccountStatus() { return accountStatus; }
    public Date getCreatedAt() { return createdAt; }

    public boolean isActive() { return accountStatus == AccountStatus.ACTIVE; }

    /** STATE - permission/UI state for this account (overridden by Student). */
    public AccountState getState() {
        return AccountStates.from(VerificationStatus.VERIFIED, accountStatus);
    }

    /** Returns "STUDENT" or "ADMIN". */
    public abstract String getRole();
}
