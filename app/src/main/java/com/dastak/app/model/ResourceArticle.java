package com.dastak.app.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** ENTITY - Country guide article stored in Firestore "resourceArticles/{articleId}". */
public class ResourceArticle {
    private final String articleId;
    private final String title;
    private final String summary;
    private final String category;
    private final String country;
    private final List<String> steps;
    private final String content;
    private final Date lastReviewed;
    private final String authorId;

    public ResourceArticle(String articleId, String title, String summary, String category,
                           String country, List<String> steps, String content,
                           Date lastReviewed, String authorId) {
        this.articleId = articleId;
        this.title = title == null ? "" : title;
        this.content = content == null ? "" : content;
        if (summary != null && !summary.trim().isEmpty()) {
            this.summary = summary.trim();
        } else if (!this.content.isEmpty()) {
            this.summary = this.content.length() > 110
                    ? this.content.substring(0, 107).trim() + "..." : this.content;
        } else {
            this.summary = "";
        }
        this.category = Topics.normalize(category);
        this.country = country == null ? "" : country;
        this.steps = steps == null ? new ArrayList<>() : new ArrayList<>(steps);
        this.lastReviewed = lastReviewed == null ? new Date() : lastReviewed;
        this.authorId = authorId == null ? "" : authorId;
    }

    @SuppressWarnings("unchecked")
    public static ResourceArticle fromDoc(DocumentSnapshot d) {
        List<String> stepList = (List<String>) d.get("steps");
        Timestamp ts = d.getTimestamp("lastReviewed", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return new ResourceArticle(
                d.getId(),
                d.getString("title"),
                d.getString("summary"),
                d.getString("category"),
                d.getString("country"),
                stepList,
                d.getString("content"),
                ts == null ? new Date() : ts.toDate(),
                d.getString("authorId")
        );
    }

    public String getArticleId() { return articleId; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public String getCategory() { return category; }
    public String getCountry() { return country; }
    public List<String> getSteps() { return steps; }
    public String getContent() { return content; }
    public Date getLastReviewed() { return lastReviewed; }
    public String getAuthorId() { return authorId; }
}
