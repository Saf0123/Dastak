package com.dastak.app.model;

import com.dastak.app.state.AccountState;
import com.dastak.app.state.AccountStates;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** ENTITY - a Pakistani student using Dastak. */
public class Student extends User {
    private final String universityId;
    private final String universityName;
    private final String city;
    private final String country;
    private String hometown;
    private String degreeProgram;
    private int yearOfStudy;
    private List<String> interests;
    private final StudyStatus studyStatus;
    private final VerificationStatus verificationStatus;
    private final String rejectionReason;

    public Student(String userId, String fullName, String email, AccountStatus accountStatus,
                   Date createdAt, String universityId, String universityName, String city,
                   String country, String hometown, String degreeProgram, int yearOfStudy,
                   List<String> interests, StudyStatus studyStatus,
                   VerificationStatus verificationStatus, String rejectionReason) {
        super(userId, fullName, email, accountStatus, createdAt);
        this.universityId = universityId;
        this.universityName = universityName;
        this.city = city;
        this.country = country;
        this.hometown = hometown;
        this.degreeProgram = degreeProgram;
        this.yearOfStudy = yearOfStudy;
        this.interests = interests == null ? new ArrayList<String>() : interests;
        this.studyStatus = studyStatus;
        this.verificationStatus = verificationStatus;
        this.rejectionReason = rejectionReason;
    }

    @Override
    public String getRole() { return "STUDENT"; }

    public String getUniversityId() { return universityId; }
    public String getUniversityName() { return universityName; }
    public String getCity() { return city; }
    public String getCountry() { return country; }
    public String getHometown() { return hometown; }
    public String getDegreeProgram() { return degreeProgram; }
    public int getYearOfStudy() { return yearOfStudy; }
    public List<String> getInterests() { return interests; }
    public StudyStatus getStudyStatus() { return studyStatus; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public String getRejectionReason() { return rejectionReason; }

    public boolean isVerified() { return verificationStatus == VerificationStatus.VERIFIED; }

    /** STATE - returns the AccountState object representing this student's current permissions. */
    @Override
    public AccountState getState() {
        return AccountStates.from(verificationStatus, getAccountStatus());
    }

    /** Class diagram: updateProfile(degree, year, hometown, interests). Updates the local object. */
    public void updateProfile(String degree, int year, String hometown, List<String> interests) {
        this.degreeProgram = degree;
        this.yearOfStudy = year;
        this.hometown = hometown;
        this.interests = interests == null ? new ArrayList<String>() : interests;
    }

    /** Class diagram: matchesFilter(hometown, city, interest). Empty values mean "any". */
    public boolean matchesFilter(String hometown, String city, String interest) {
        boolean h = hometown == null || hometown.isEmpty() || hometown.equalsIgnoreCase(this.hometown);
        boolean c = city == null || city.isEmpty() || city.equalsIgnoreCase(this.city);
        boolean i = interest == null || interest.isEmpty() || interests.contains(interest);
        return h && c && i;
    }

    /** "AK" for "Ayesha Khan" - used for the round avatar. */
    public String getInitials() {
        String name = getFullName() == null ? "" : getFullName().trim();
        if (name.isEmpty()) return "?";
        String[] parts = name.split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    @SuppressWarnings("unchecked")
    public static Student fromDoc(DocumentSnapshot d) {
        String uniName = d.getString("universityName");
        if (uniName == null) uniName = d.getString("university");
        String deg = d.getString("degreeProgram");
        if (deg == null) deg = d.getString("degree");
        Long y = d.getLong("yearOfStudy");
        if (y == null) y = d.getLong("year");
        Timestamp ts = d.getTimestamp("createdAt");
        Date created = ts == null ? new Date() : ts.toDate();
        List<String> list = (List<String>) d.get("interests");
        String name = d.getString("fullName");
        return new Student(
                d.getId(),
                name == null ? "" : name,
                null,
                AccountStatus.from(d.getString("accountStatus")),
                created,
                d.getString("universityId"),
                uniName,
                d.getString("city"),
                d.getString("country"),
                orEmpty(d.getString("hometown")),
                orEmpty(deg),
                y == null ? 0 : y.intValue(),
                list == null ? new ArrayList<String>() : list,
                StudyStatus.from(d.getString("studyStatus")),
                VerificationStatus.from(d.getString("verificationStatus")),
                orEmpty(d.getString("rejectionReason"))
        );
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    public String degreeLine() {
        return orEmpty(degreeProgram) + (yearOfStudy > 0 ? " \u00B7 Year " + yearOfStudy : "");
    }

    public String livesInLine() {
        return orEmpty(city) + (country == null || country.isEmpty() ? "" : ", " + country);
    }

    public String hometownLine() {
        return orEmpty(hometown) + (hometown == null || hometown.isEmpty() ? "" : ", Pakistan");
    }

    public String searchSubtitle() {
        return orEmpty(universityName) + (hometown == null || hometown.isEmpty() ? "" : " \u00B7 from " + hometown);
    }
}
