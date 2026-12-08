package com.dastak.app.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Date;
import java.util.Locale;

/** ENTITY - content moderation report stored in "reports/{reportId}". */
public class Report {
    public static final String TYPE_QUESTION = "QUESTION";
    public static final String TYPE_ANSWER = "ANSWER";
    public static final String TYPE_MESSAGE = "MESSAGE";

    private final String reportId;
    private final String reporterId;
    private final String targetType;
    private final String targetId;
    private final String reason;
    private final ReportStatus status;
    private final Date createdAt;
    private final String contentPreview;
    private final String adminNote;
    private final String reviewedBy;
    private final Date reviewedAt;

    public Report(String reportId, String reporterId, String targetType, String targetId,
                  String reason, ReportStatus status, Date createdAt, String contentPreview,
                  String adminNote, String reviewedBy, Date reviewedAt) {
        this.reportId = reportId;
        this.reporterId = reporterId == null ? "" : reporterId;
        this.targetType = normalizeType(targetType);
        this.targetId = targetId == null ? "" : targetId;
        this.reason = reason == null ? "" : reason;
        this.status = status == null ? ReportStatus.OPEN : status;
        this.createdAt = createdAt == null ? new Date(0) : createdAt;
        this.contentPreview = contentPreview == null ? "" : contentPreview;
        this.adminNote = adminNote == null ? "" : adminNote;
        this.reviewedBy = reviewedBy == null ? "" : reviewedBy;
        this.reviewedAt = reviewedAt;
    }

    public static Report fromDoc(DocumentSnapshot d) {
        Timestamp created = d.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        Timestamp reviewed = d.getTimestamp("reviewedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return new Report(
                d.getId(),
                d.getString("reporterId"),
                d.getString("targetType"),
                d.getString("targetId"),
                d.getString("reason"),
                ReportStatus.from(d.getString("status")),
                created == null ? new Date(0) : created.toDate(),
                d.getString("contentPreview"),
                d.getString("adminNote"),
                d.getString("reviewedBy"),
                reviewed == null ? null : reviewed.toDate()
        );
    }

    public static String normalizeType(String raw) {
        if (raw == null || raw.trim().isEmpty()) return TYPE_QUESTION;
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        if ("MESSAGE".equals(upper)) return TYPE_MESSAGE;
        if ("ANSWER".equals(upper)) return TYPE_ANSWER;
        if ("QUESTION".equals(upper)) return TYPE_QUESTION;
        return upper;
    }

    public String getReportId() { return reportId; }
    public String getReporterId() { return reporterId; }
    public String getTargetType() { return targetType; }
    public String getTargetId() { return targetId; }
    public String getReason() { return reason; }
    public ReportStatus getStatus() { return status; }
    public Date getCreatedAt() { return createdAt; }
    public String getContentPreview() { return contentPreview; }
    public String getAdminNote() { return adminNote; }
    public String getReviewedBy() { return reviewedBy; }
    public Date getReviewedAt() { return reviewedAt; }

    public boolean isMessage() { return TYPE_MESSAGE.equals(targetType); }
}
