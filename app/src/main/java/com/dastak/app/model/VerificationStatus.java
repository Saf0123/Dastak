package com.dastak.app.model;

/** Verification state of a student (report: VerificationStatus enumeration). */
public enum VerificationStatus {
    UNVERIFIED, PENDING, VERIFIED, REJECTED;

    public static VerificationStatus from(String value) {
        if (value == null) return UNVERIFIED;
        try { return valueOf(value); } catch (IllegalArgumentException e) { return UNVERIFIED; }
    }
}
