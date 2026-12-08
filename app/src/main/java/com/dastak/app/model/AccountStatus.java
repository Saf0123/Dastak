package com.dastak.app.model;

/** Status of an account (report: AccountStatus enumeration). */
public enum AccountStatus {
    ACTIVE, SUSPENDED;

    public static AccountStatus from(String value) {
        if (value == null) return ACTIVE;
        try { return valueOf(value); } catch (IllegalArgumentException e) { return ACTIVE; }
    }
}
