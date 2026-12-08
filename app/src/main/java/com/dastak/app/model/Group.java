package com.dastak.app.model;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class Group {
    public static final String TYPE_CITY = "city";
    public static final String TYPE_UNIVERSITY = "university";
    public static final String TYPE_INTEREST = "interest";

    public String id;
    public String name;
    public String type;
    public String description;
    public String location;
    public String country;
    public long memberCount;
    public List<String> memberIds = new ArrayList<>();

    @SuppressWarnings("unchecked")
    public static Group fromDoc(DocumentSnapshot d) {
        Group g = new Group();
        g.id = d.getId();
        g.name = d.getString("name");
        g.type = d.getString("type");
        g.description = d.getString("description");
        g.location = d.getString("location");
        g.country = d.getString("country");
        Long count = d.getLong("memberCount");
        g.memberCount = count == null ? 0 : count;
        List<String> ids = (List<String>) d.get("memberIds");
        if (ids != null) g.memberIds = ids;
        return g;
    }

    public boolean isMember(String uid) {
        return uid != null && memberIds.contains(uid);
    }

    public String typeLabel() {
        if (TYPE_CITY.equals(type)) return "City group";
        if (TYPE_UNIVERSITY.equals(type)) return "University group";
        return "Interest group";
    }
}
