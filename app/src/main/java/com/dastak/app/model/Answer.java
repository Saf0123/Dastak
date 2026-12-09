package com.dastak.app.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** ENTITY - Answer to a Q&A question stored in Firestore "answers/{answerId}". */
public class Answer {
    private final String answerId;
    private final String questionId;
    private final String authorId;
    private final String authorName;
    private final boolean authorVerified;
    private final String text;
    private final Date createdAt;
    private final long upvotes;
    private final List<String> upvotedBy;
    private final boolean accepted;
    private final boolean hidden;

    public Answer(String answerId, String questionId, String authorId, String authorName,
                  boolean authorVerified, String text, Date createdAt, long upvotes,
                  List<String> upvotedBy, boolean accepted, boolean hidden) {
        this.answerId = answerId;
        this.questionId = questionId == null ? "" : questionId;
        this.authorId = authorId == null ? "" : authorId;
        this.authorName = authorName == null ? "Student" : authorName;
        this.authorVerified = authorVerified;
        this.text = text == null ? "" : text;
        this.createdAt = createdAt == null ? new Date() : createdAt;
        this.upvotes = upvotes;
        this.upvotedBy = upvotedBy == null ? new ArrayList<>() : new ArrayList<>(upvotedBy);
        this.accepted = accepted;
        this.hidden = hidden;
    }

    @SuppressWarnings("unchecked")
    public static Answer fromDoc(DocumentSnapshot d) {
        Boolean verified = d.getBoolean("authorVerified");
        Timestamp ts = d.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        Long votes = d.getLong("upvotes");
        List<String> voters = (List<String>) d.get("upvotedBy");
        Boolean acc = d.getBoolean("accepted");
        Boolean hid = d.getBoolean("hidden");
        return new Answer(
                d.getId(),
                d.getString("questionId"),
                d.getString("authorId"),
                d.getString("authorName"),
                verified != null && verified,
                d.getString("text"),
                ts == null ? new Date() : ts.toDate(),
                votes == null ? 0L : votes,
                voters,
                acc != null && acc,
                hid != null && hid
        );
    }

    public String getAnswerId() { return answerId; }
    public String getQuestionId() { return questionId; }
    public String getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public boolean isAuthorVerified() { return authorVerified; }
    public String getText() { return text; }
    public Date getCreatedAt() { return createdAt; }
    public long getUpvotes() { return upvotes; }
    public List<String> getUpvotedBy() { return upvotedBy; }
    public boolean isAccepted() { return accepted; }
    public boolean isHidden() { return hidden; }

    public boolean isUpvotedBy(String uid) {
        return uid != null && upvotedBy.contains(uid);
    }
}
