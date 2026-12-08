package com.dastak.app.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Date;

/** ENTITY - student verification request stored in "verificationRequests/{requestId}". */
public class VerificationRequest {
    private final String requestId;
    private final String studentId;
    private final String studentName;
    private final String universityName;
    private final String email;
    private final String method;
    private final VerificationStatus status;
    private final String rejectionReason;
    private final Date submittedAt;
    private final String evidenceId;
    private final String reviewedBy;
    private final Date reviewedAt;

    public VerificationRequest(String requestId, String studentId, String studentName,
                               String universityName, String email, String method,
                               VerificationStatus status, String rejectionReason,
                               Date submittedAt, String evidenceId, String reviewedBy,
                               Date reviewedAt) {
        this.requestId = requestId;
        this.studentId = studentId == null ? "" : studentId;
        this.studentName = studentName == null ? "Student" : studentName;
        this.universityName = universityName == null ? "" : universityName;
        this.email = email == null ? "" : email;
        this.method = method == null ? "STUDENT_ID" : method;
        this.status = status == null ? VerificationStatus.PENDING : status;
        this.rejectionReason = rejectionReason == null ? "" : rejectionReason;
        this.submittedAt = submittedAt == null ? new Date(0) : submittedAt;
        this.evidenceId = evidenceId == null ? "" : evidenceId;
        this.reviewedBy = reviewedBy == null ? "" : reviewedBy;
        this.reviewedAt = reviewedAt;
    }

    public static VerificationRequest fromDoc(DocumentSnapshot d) {
        Timestamp sub = d.getTimestamp("submittedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        Timestamp rev = d.getTimestamp("reviewedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return new VerificationRequest(
                d.getId(),
                d.getString("studentId"),
                d.getString("studentName"),
                d.getString("universityName"),
                d.getString("email"),
                d.getString("method"),
                VerificationStatus.from(d.getString("status")),
                d.getString("rejectionReason"),
                sub == null ? new Date(0) : sub.toDate(),
                d.getString("evidenceId"),
                d.getString("reviewedBy"),
                rev == null ? null : rev.toDate()
        );
    }

    public String getRequestId() { return requestId; }
    public String getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
    public String getUniversityName() { return universityName; }
    public String getEmail() { return email; }
    public String getMethod() { return method; }
    public VerificationStatus getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
    public Date getSubmittedAt() { return submittedAt; }
    public String getEvidenceId() { return evidenceId; }
    public String getReviewedBy() { return reviewedBy; }
    public Date getReviewedAt() { return reviewedAt; }
}
