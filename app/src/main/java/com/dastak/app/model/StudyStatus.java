package com.dastak.app.model;

/** Where the student is in their journey (report: StudyStatus enumeration). */
public enum StudyStatus {
    PRE_DEPARTURE, CURRENTLY_ABROAD, ALUMNI;

    public static StudyStatus from(String value) {
        if (value == null) return CURRENTLY_ABROAD;
        try { return valueOf(value); } catch (IllegalArgumentException e) { return CURRENTLY_ABROAD; }
    }
}
