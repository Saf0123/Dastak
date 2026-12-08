package com.dastak.app.model;

import java.util.Locale;

/** Status of a moderation report (matches Firestore UPPERCASE values). */
public enum ReportStatus {
    OPEN, RESOLVED, DISMISSED;

    public static ReportStatus from(String value) {
        if (value == null) return OPEN;
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return OPEN;
        }
    }

    public String label() {
        switch (this) {
            case RESOLVED: return "Resolved";
            case DISMISSED: return "Dismissed";
            case OPEN:
            default: return "Open";
        }
    }
}
