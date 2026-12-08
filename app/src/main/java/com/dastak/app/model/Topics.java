package com.dastak.app.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Canonical UPPERCASE topic/category codes stored in Firestore and their UI display labels. */
public final class Topics {
    public static final String ALL = "ALL";
    public static final String VISA = "VISA";
    public static final String HOUSING = "HOUSING";
    public static final String JOBS = "JOBS";
    public static final String BANKING = "BANKING";
    public static final String UNIVERSITY = "UNIVERSITY";
    public static final String GENERAL = "GENERAL";
    public static final String HEALTH = "HEALTH";
    public static final String TRANSPORT = "TRANSPORT";
    public static final String SCHOLARSHIPS = "SCHOLARSHIPS";
    public static final String EMBASSY = "EMBASSY";

    private static final Map<String, String> TOPIC_LABELS = new LinkedHashMap<>();
    private static final Map<String, String> CATEGORY_LABELS = new LinkedHashMap<>();

    static {
        TOPIC_LABELS.put(VISA, "Visa");
        TOPIC_LABELS.put(HOUSING, "Housing");
        TOPIC_LABELS.put(JOBS, "Jobs");
        TOPIC_LABELS.put(BANKING, "Banking");
        TOPIC_LABELS.put(UNIVERSITY, "University");
        TOPIC_LABELS.put(GENERAL, "General");

        CATEGORY_LABELS.put(VISA, "Visa rules");
        CATEGORY_LABELS.put(JOBS, "Work hours");
        CATEGORY_LABELS.put(SCHOLARSHIPS, "Scholarships");
        CATEGORY_LABELS.put(BANKING, "Banking");
        CATEGORY_LABELS.put(HOUSING, "Housing");
        CATEGORY_LABELS.put(HEALTH, "Health");
        CATEGORY_LABELS.put(TRANSPORT, "Transport");
        CATEGORY_LABELS.put(EMBASSY, "Embassy contacts");
        CATEGORY_LABELS.put(GENERAL, "General");
    }

    private Topics() { }

    public static List<String> qaFilterTopics() {
        return Collections.unmodifiableList(Arrays.asList(ALL, VISA, HOUSING, JOBS, BANKING, GENERAL));
    }

    public static List<String> askQuestionTopics() {
        return Collections.unmodifiableList(Arrays.asList(VISA, HOUSING, JOBS, BANKING, UNIVERSITY, GENERAL));
    }

    public static List<String> resourceCategories() {
        return Collections.unmodifiableList(Arrays.asList(
                VISA, JOBS, SCHOLARSHIPS, BANKING, HOUSING, HEALTH, TRANSPORT, EMBASSY));
    }

    public static List<String> publishCategories() {
        return Collections.unmodifiableList(Arrays.asList(
                VISA, HOUSING, JOBS, BANKING, HEALTH, TRANSPORT, SCHOLARSHIPS, EMBASSY, GENERAL));
    }

    public static String normalize(String raw) {
        if (raw == null) return GENERAL;
        String key = raw.trim().toUpperCase(Locale.ROOT);
        if (key.isEmpty()) return GENERAL;
        for (Map.Entry<String, String> e : TOPIC_LABELS.entrySet()) {
            if (e.getKey().equals(key) || e.getValue().equalsIgnoreCase(raw.trim())) return e.getKey();
        }
        for (Map.Entry<String, String> e : CATEGORY_LABELS.entrySet()) {
            if (e.getKey().equals(key) || e.getValue().equalsIgnoreCase(raw.trim())) return e.getKey();
        }
        return key;
    }

    public static String topicLabel(String code) {
        if (ALL.equalsIgnoreCase(code)) return "All";
        String key = normalize(code);
        String label = TOPIC_LABELS.get(key);
        if (label != null) return label;
        label = CATEGORY_LABELS.get(key);
        return label != null ? label : key;
    }

    public static String categoryLabel(String code) {
        String key = normalize(code);
        String label = CATEGORY_LABELS.get(key);
        if (label != null) return label;
        label = TOPIC_LABELS.get(key);
        return label != null ? label : key;
    }
}
