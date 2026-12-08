package com.dastak.app.model;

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
}
