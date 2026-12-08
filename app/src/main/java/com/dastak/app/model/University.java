package com.dastak.app.model;

/** ENTITY - a university. Documents live in the Firestore collection "universities". */
public class University {
    private final String universityId;
    private final String name;
    private final String city;
    private final String country;
    private final String emailDomain;

    public University(String universityId, String name, String city, String country, String emailDomain) {
        this.universityId = universityId;
        this.name = name;
        this.city = city;
        this.country = country;
        this.emailDomain = emailDomain == null ? "" : emailDomain.toLowerCase();
    }

    public String getUniversityId() { return universityId; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getCountry() { return country; }
    public String getEmailDomain() { return emailDomain; }

    /** Class diagram: isValidEmailDomain(email). */
    public boolean isValidEmailDomain(String email) {
        if (email == null || !email.contains("@")) return false;
        String domain = email.substring(email.indexOf('@') + 1).toLowerCase();
        return domain.equals(emailDomain);
    }

    /** The dropdown on the Register screen shows this text. */
    @Override
    public String toString() { return name; }
}
