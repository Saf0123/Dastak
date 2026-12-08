package com.dastak.app.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** ENTITY - Q&A question stored in Firestore "questions/{questionId}". */
public class Question {
    public static final int MAX_TOPICS = 3;

    private final String questionId;
    private final String title;
    private final String details;
    private final List<String> topics;
    private final String country;
    private final String authorId;
    private final String authorName;
    private final Date createdAt;
    private final long answerCount;
    private final boolean resolved;
    private final String acceptedAnswerId;
    private final boolean hidden;

    public Question(String questionId, String title, String details, List<String> topics,
                    String country, String authorId, String authorName, Date createdAt,
                    long answerCount, boolean resolved, String acceptedAnswerId, boolean hidden) {
        this.questionId = questionId;
        this.title = title == null ? "" : title;
        this.details = details == null ? "" : details;
        this.topics = topics == null ? new ArrayList<>() : new ArrayList<>(topics);
        this.country = country == null ? "" : country;
        this.authorId = authorId == null ? "" : authorId;
        this.authorName = authorName == null ? "Student" : authorName;
        this.createdAt = createdAt == null ? new Date() : createdAt;
        this.answerCount = answerCount;
        this.resolved = resolved;
        this.acceptedAnswerId = acceptedAnswerId == null ? "" : acceptedAnswerId;
        this.hidden = hidden;
    }

    @SuppressWarnings("unchecked")
    public static Question fromDoc(DocumentSnapshot d) {
        List<String> rawTopics = (List<String>) d.get("topics");
        List<String> normalized = new ArrayList<>();
        if (rawTopics != null) {
            for (String t : rawTopics) {
                if (t != null && !t.trim().isEmpty()) normalized.add(Topics.normalize(t));
            }
        }
        Timestamp ts = d.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        Long count = d.getLong("answerCount");
        Boolean res = d.getBoolean("resolved");
        Boolean hid = d.getBoolean("hidden");
        return new Question(
                d.getId(),
                d.getString("title"),
                d.getString("details"),
                normalized,
                d.getString("country"),
                d.getString("authorId"),
                d.getString("authorName"),
                ts == null ? new Date() : ts.toDate(),
                count == null ? 0L : count,
                res != null && res,
                d.getString("acceptedAnswerId"),
                hid != null && hid
        );
    }

    public String getQuestionId() { return questionId; }
    public String getTitle() { return title; }
    public String getDetails() { return details; }
    public List<String> getTopics() { return topics; }
    public String getCountry() { return country; }
    public String getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public Date getCreatedAt() { return createdAt; }
    public long getAnswerCount() { return answerCount; }
    public boolean isResolved() { return resolved; }
    public String getAcceptedAnswerId() { return acceptedAnswerId; }
    public boolean isHidden() { return hidden; }

    public String getPrimaryTopic() {
        return topics.isEmpty() ? Topics.GENERAL : topics.get(0);
    }
}
