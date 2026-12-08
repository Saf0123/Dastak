package com.dastak.app.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Converts a Firestore "users" document into a Student or an Administrator. */
public final class UserMapper {
    private UserMapper() { }

    @SuppressWarnings("unchecked")
    public static User fromDocument(DocumentSnapshot d, String email) {
        String role = d.getString("role");
        Timestamp ts = d.getTimestamp("createdAt");
        Date created = ts == null ? new Date() : ts.toDate();
        AccountStatus status = AccountStatus.from(d.getString("accountStatus"));
        String name = d.getString("fullName") == null ? "" : d.getString("fullName");

        if ("ADMIN".equals(role)) {
            List<String> perms = (List<String>) d.get("permissions");
            return new Administrator(d.getId(), name, email, status, created,
                    perms == null ? new ArrayList<String>() : perms);
        }
        Long year = d.getLong("yearOfStudy");
        List<String> interests = (List<String>) d.get("interests");
        return new Student(d.getId(), name, email, status, created,
                d.getString("universityId"), d.getString("universityName"),
                d.getString("city"), d.getString("country"),
                orEmpty(d.getString("hometown")), orEmpty(d.getString("degreeProgram")),
                year == null ? 0 : year.intValue(),
                interests == null ? new ArrayList<String>() : interests,
                StudyStatus.from(d.getString("studyStatus")),
                VerificationStatus.from(d.getString("verificationStatus")),
                orEmpty(d.getString("rejectionReason")));
    }

    private static String orEmpty(String s) { return s == null ? "" : s; }
}
