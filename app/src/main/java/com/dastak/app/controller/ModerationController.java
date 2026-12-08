package com.dastak.app.controller;

import android.util.Log;

import com.dastak.app.community.CommunityController;
import com.dastak.app.model.AccountStatus;
import com.dastak.app.model.Administrator;
import com.dastak.app.model.Answer;
import com.dastak.app.model.Message;
import com.dastak.app.model.Question;
import com.dastak.app.model.Report;
import com.dastak.app.model.ReportStatus;
import com.dastak.app.model.Student;
import com.dastak.app.model.User;
import com.dastak.app.model.VerificationRequest;
import com.dastak.app.model.VerificationStatus;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * CONTROL - Admin verification review, report moderation, and user suspension.
 * Uses single-field Firestore queries (no composite indexes) and atomic WriteBatches.
 */
public class ModerationController {
    private static final String TAG = "DastakModeration";
    private static ModerationController instance;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private ModerationController() { }

    public static synchronized ModerationController getInstance() {
        if (instance == null) instance = new ModerationController();
        return instance;
    }

    public static class DashboardCounts {
        public final int pendingVerifications;
        public final int openReports;

        public DashboardCounts(int pendingVerifications, int openReports) {
            this.pendingVerifications = pendingVerifications;
            this.openReports = openReports;
        }
    }

    public static class VerificationDetails {
        public final VerificationRequest request;
        public final Student student;
        public final String imageBase64;

        public VerificationDetails(VerificationRequest request, Student student, String imageBase64) {
            this.request = request;
            this.student = student;
            this.imageBase64 = imageBase64 == null ? "" : imageBase64;
        }
    }

    public interface ReviewCallback {
        void onComplete(boolean approved, String autoJoinWarning);
        void onError(String message);
    }

    public static class ReportDetails {
        public final Report report;
        public final String reporterName;
        public final String contentTitle;
        public final String contentText;
        public final String authorId;
        public final String authorName;
        public final String authorRole;
        public final AccountStatus authorAccountStatus;
        public final boolean contentHidden;
        public final boolean contentFound;
        public final String contentMissingReason;

        public ReportDetails(Report report, String reporterName, String contentTitle,
                             String contentText, String authorId, String authorName,
                             String authorRole, AccountStatus authorAccountStatus,
                             boolean contentHidden, boolean contentFound,
                             String contentMissingReason) {
            this.report = report;
            this.reporterName = reporterName == null || reporterName.isEmpty() ? "Student" : reporterName;
            this.contentTitle = contentTitle == null ? "" : contentTitle;
            this.contentText = contentText == null ? "" : contentText;
            this.authorId = authorId == null ? "" : authorId;
            this.authorName = authorName == null ? "" : authorName;
            this.authorRole = authorRole == null ? "" : authorRole;
            this.authorAccountStatus = authorAccountStatus == null ? AccountStatus.ACTIVE : authorAccountStatus;
            this.contentHidden = contentHidden;
            this.contentFound = contentFound;
            this.contentMissingReason = contentMissingReason == null ? "" : contentMissingReason;
        }
    }

    // ---------- Dashboard & Verifications ----------

    public void getDashboardCounts(final Callback<DashboardCounts> cb) {
        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(User admin) {
                db.collection("verificationRequests")
                        .whereEqualTo("status", VerificationStatus.PENDING.name())
                        .get()
                        .addOnSuccessListener(verSnap ->
                                db.collection("reports")
                                        .whereEqualTo("status", ReportStatus.OPEN.name())
                                        .get()
                                        .addOnSuccessListener(repSnap ->
                                                cb.onSuccess(new DashboardCounts(verSnap.size(), repSnap.size())))
                                        .addOnFailureListener(e -> {
                                            Log.e(TAG, "getDashboardCounts reports failed", e);
                                            cb.onError(AuthController.friendlyError(e));
                                        }))
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "getDashboardCounts verifications failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    public void getPendingVerifications(final Callback<List<VerificationRequest>> cb) {
        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(User admin) {
                db.collection("verificationRequests")
                        .whereEqualTo("status", VerificationStatus.PENDING.name())
                        .get()
                        .addOnSuccessListener(snap -> {
                            List<VerificationRequest> out = new ArrayList<>();
                            for (DocumentSnapshot d : snap.getDocuments()) {
                                out.add(VerificationRequest.fromDoc(d));
                            }
                            Collections.sort(out, (a, b) -> b.getSubmittedAt().compareTo(a.getSubmittedAt()));
                            cb.onSuccess(out);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "getPendingVerifications failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    public void getVerificationDetails(final String requestId, final Callback<VerificationDetails> cb) {
        if (requestId == null || requestId.trim().isEmpty()) {
            cb.onError("Verification request not found.");
            return;
        }
        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(User admin) {
                db.collection("verificationRequests").document(requestId).get()
                        .addOnSuccessListener(reqDoc -> {
                            if (!reqDoc.exists()) {
                                cb.onError("This verification request no longer exists.");
                                return;
                            }
                            final VerificationRequest req = VerificationRequest.fromDoc(reqDoc);
                            loadStudentAndEvidence(req, cb);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "getVerificationDetails request failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    private void loadStudentAndEvidence(final VerificationRequest req,
                                        final Callback<VerificationDetails> cb) {
        db.collection("users").document(req.getStudentId()).get()
                .addOnSuccessListener(userDoc -> {
                    final Student student = userDoc.exists() ? Student.fromDoc(userDoc) : null;
                    String evidenceId = req.getEvidenceId();
                    if (evidenceId == null || evidenceId.isEmpty()) {
                        cb.onSuccess(new VerificationDetails(req, student, ""));
                        return;
                    }
                    db.collection("verificationEvidence").document(evidenceId).get()
                            .addOnSuccessListener(evDoc -> {
                                String base64 = evDoc.exists() ? evDoc.getString("imageBase64") : "";
                                cb.onSuccess(new VerificationDetails(req, student, base64));
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "load evidence failed", e);
                                cb.onError(AuthController.friendlyError(e));
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "load student failed", e);
                    cb.onError(AuthController.friendlyError(e));
                });
    }

    /**
     * Approves or rejects a verification request in one WriteBatch, updating the request,
     * updating the student user document, and deleting the ID image evidence.
     * On approval, adds THAT student (never the admin) to matching city/university default groups.
     */
    public void reviewVerification(final VerificationRequest req, final Student student,
                                   final boolean approve, final String rejectionReason,
                                   final ReviewCallback cb) {
        if (req == null || req.getStudentId().isEmpty()) {
            cb.onError("Verification request is incomplete.");
            return;
        }
        final String cleanReason = rejectionReason == null ? "" : rejectionReason.trim();
        if (!approve && cleanReason.isEmpty()) {
            cb.onError("Enter a rejection reason for the student.");
            return;
        }

        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(User admin) {
                VerificationStatus nextStatus = approve ? VerificationStatus.VERIFIED : VerificationStatus.REJECTED;
                String storedReason = approve ? "" : cleanReason;

                WriteBatch batch = db.batch();
                DocumentReference reqRef = db.collection("verificationRequests").document(req.getRequestId());
                batch.update(reqRef,
                        "status", nextStatus.name(),
                        "rejectionReason", storedReason,
                        "reviewedBy", admin.getUserId(),
                        "reviewedAt", FieldValue.serverTimestamp());

                DocumentReference userRef = db.collection("users").document(req.getStudentId());
                batch.update(userRef,
                        "verificationStatus", nextStatus.name(),
                        "rejectionReason", storedReason);

                if (!req.getEvidenceId().isEmpty()) {
                    batch.delete(db.collection("verificationEvidence").document(req.getEvidenceId()));
                }

                batch.commit()
                        .addOnSuccessListener(v -> {
                            if (!approve) {
                                cb.onComplete(false, null);
                                return;
                            }
                            String targetUid = student != null ? student.getUserId() : req.getStudentId();
                            String targetCity = student != null && student.getCity() != null ? student.getCity() : "";
                            String targetUni = student != null && student.getUniversityName() != null
                                    ? student.getUniversityName()
                                    : req.getUniversityName();

                            CommunityController.getInstance().autoJoinDefaultGroups(
                                    targetUid, targetCity, targetUni,
                                    new com.dastak.app.util.Callback<Void>() {
                                        @Override
                                        public void onSuccess(Void unused) {
                                            cb.onComplete(true, null);
                                        }

                                        @Override
                                        public void onError(String message) {
                                            Log.w(TAG, "autoJoinDefaultGroups failed for " + targetUid + ": " + message);
                                            cb.onComplete(true,
                                                    "Student approved, but adding default groups failed: " + message);
                                        }
                                    });
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "reviewVerification batch failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    public void retryAutoJoin(final String studentUid, final String city, final String universityName,
                              final Callback<Void> cb) {
        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(User admin) {
                CommunityController.getInstance().autoJoinDefaultGroups(
                        studentUid,
                        city == null ? "" : city,
                        universityName == null ? "" : universityName,
                        new com.dastak.app.util.Callback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                cb.onSuccess(null);
                            }

                            @Override
                            public void onError(String message) {
                                cb.onError(message);
                            }
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    // ---------- Reports & Moderation ----------

    public void getOpenReports(final Callback<List<Report>> cb) {
        getReports(ReportStatus.OPEN, cb);
    }

    public void getReports(final ReportStatus statusFilter, final Callback<List<Report>> cb) {
        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(User admin) {
                ReportStatus effective = statusFilter == null ? ReportStatus.OPEN : statusFilter;
                db.collection("reports")
                        .whereEqualTo("status", effective.name())
                        .get()
                        .addOnSuccessListener(snap -> {
                            List<Report> out = new ArrayList<>();
                            for (DocumentSnapshot d : snap.getDocuments()) {
                                out.add(Report.fromDoc(d));
                            }
                            Collections.sort(out, (a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
                            cb.onSuccess(out);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "getReports failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    public void getReportDetails(final String reportId, final Callback<ReportDetails> cb) {
        if (reportId == null || reportId.trim().isEmpty()) {
            cb.onError("Report not found.");
            return;
        }
        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(User admin) {
                db.collection("reports").document(reportId).get()
                        .addOnSuccessListener(repDoc -> {
                            if (!repDoc.exists()) {
                                cb.onError("This report no longer exists.");
                                return;
                            }
                            final Report report = Report.fromDoc(repDoc);
                            loadReporterAndTarget(report, cb);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "getReportDetails failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    private void loadReporterAndTarget(final Report report, final Callback<ReportDetails> cb) {
        if (report.getReporterId().isEmpty()) {
            loadTargetContent(report, "Unknown", cb);
            return;
        }
        db.collection("users").document(report.getReporterId()).get()
                .addOnSuccessListener(repUser -> {
                    String name = repUser.exists() ? repUser.getString("fullName") : "Student";
                    loadTargetContent(report, name, cb);
                })
                .addOnFailureListener(e -> loadTargetContent(report, "Student", cb));
    }

    private void loadTargetContent(final Report report, final String reporterName,
                                   final Callback<ReportDetails> cb) {
        DocumentReference targetRef = resolveTargetRef(report.getTargetType(), report.getTargetId());
        if (targetRef == null) {
            String reason = report.isMessage()
                    ? "Saved message report lacks the chat/group path in targetId (only has ID: \"" + report.getTargetId() + "\")."
                    : "Target document reference could not be resolved.";
            cb.onSuccess(new ReportDetails(
                    report, reporterName, "", report.getContentPreview(),
                    "", "", "", AccountStatus.ACTIVE, false, false, reason));
            return;
        }

        targetRef.get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        cb.onSuccess(new ReportDetails(
                                report, reporterName, "", report.getContentPreview(),
                                "", "", "", AccountStatus.ACTIVE, false, false,
                                "The reported content document was deleted or no longer exists."));
                        return;
                    }
                    String title = "";
                    String body = "";
                    String authorId = "";
                    String authorName = "";
                    boolean hidden = false;

                    if (Report.TYPE_QUESTION.equals(report.getTargetType())) {
                        Question q = Question.fromDoc(doc);
                        title = q.getTitle();
                        body = q.getDetails();
                        authorId = q.getAuthorId();
                        authorName = q.getAuthorName();
                        hidden = q.isHidden();
                    } else if (Report.TYPE_ANSWER.equals(report.getTargetType())) {
                        Answer a = Answer.fromDoc(doc);
                        body = a.getText();
                        authorId = a.getAuthorId();
                        authorName = a.getAuthorName();
                        hidden = a.isHidden();
                    } else {
                        Message m = Message.fromDoc(doc);
                        body = m.text;
                        authorId = m.senderId;
                        authorName = m.senderName;
                        hidden = m.hidden;
                    }

                    loadAuthorStatus(report, reporterName, title, body, authorId, authorName, hidden, cb);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "loadTargetContent failed", e);
                    cb.onError(AuthController.friendlyError(e));
                });
    }

    private void loadAuthorStatus(final Report report, final String reporterName,
                                  final String title, final String body,
                                  final String authorId, final String authorName,
                                  final boolean hidden, final Callback<ReportDetails> cb) {
        if (authorId == null || authorId.trim().isEmpty()) {
            cb.onSuccess(new ReportDetails(
                    report, reporterName, title, body, "", authorName,
                    "", AccountStatus.ACTIVE, hidden, true, ""));
            return;
        }
        db.collection("users").document(authorId).get()
                .addOnSuccessListener(authorDoc -> {
                    String role = authorDoc.exists() ? authorDoc.getString("role") : "";
                    String resolvedName = authorDoc.exists() && authorDoc.getString("fullName") != null
                            ? authorDoc.getString("fullName") : authorName;
                    AccountStatus status = authorDoc.exists()
                            ? AccountStatus.from(authorDoc.getString("accountStatus"))
                            : AccountStatus.ACTIVE;
                    cb.onSuccess(new ReportDetails(
                            report, reporterName, title, body, authorId, resolvedName,
                            role, status, hidden, true, ""));
                })
                .addOnFailureListener(e -> cb.onSuccess(new ReportDetails(
                        report, reporterName, title, body, authorId, authorName,
                        "", AccountStatus.ACTIVE, hidden, true, "")));
    }

    /** Class diagram: resolveReport(reportId, status, adminNote). */
    public void resolveReport(final Report report, final ReportStatus status, final String adminNote,
                              final Callback<Void> cb) {
        boolean shouldHide = status == ReportStatus.RESOLVED;
        executeReportAction(report, status, adminNote, shouldHide, false, cb);
    }

    /** Class diagram: hideContent(targetType, targetId). */
    public void hideContent(final String targetType, final String targetId, final Callback<Void> cb) {
        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(User admin) {
                DocumentReference ref = resolveTargetRef(Report.normalizeType(targetType), targetId);
                if (ref == null) {
                    cb.onError("Cannot locate content to hide.");
                    return;
                }
                ref.update("hidden", true)
                        .addOnSuccessListener(v -> cb.onSuccess(null))
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "hideContent failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    /** Class diagram: suspendUser(userId). Never suspends self or an ADMIN. */
    public void suspendUser(final String userId, final Callback<Void> cb) {
        if (userId == null || userId.trim().isEmpty()) {
            cb.onError("User ID is missing.");
            return;
        }
        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(User admin) {
                if (userId.equals(admin.getUserId())) {
                    cb.onError("You cannot suspend your own account.");
                    return;
                }
                db.collection("users").document(userId).get()
                        .addOnSuccessListener(doc -> {
                            if (!doc.exists()) {
                                cb.onError("Author account could not be found.");
                                return;
                            }
                            if ("ADMIN".equalsIgnoreCase(doc.getString("role"))) {
                                cb.onError("Administrator accounts cannot be suspended.");
                                return;
                            }
                            doc.getReference().update("accountStatus", AccountStatus.SUSPENDED.name())
                                    .addOnSuccessListener(v -> cb.onSuccess(null))
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "suspendUser failed", e);
                                        cb.onError(AuthController.friendlyError(e));
                                    });
                        })
                        .addOnFailureListener(e -> cb.onError(AuthController.friendlyError(e)));
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    /**
     * Executes Dismiss, Resolve (hide content), or Remove and Suspend in ONE atomic WriteBatch.
     */
    public void executeReportAction(final Report report, final ReportStatus nextStatus,
                                    final String adminNote, final boolean hideTarget,
                                    final boolean suspendAuthor, final Callback<Void> cb) {
        if (report == null || report.getReportId().isEmpty()) {
            cb.onError("Report is missing.");
            return;
        }
        final ReportStatus status = nextStatus == null ? ReportStatus.RESOLVED : nextStatus;
        final String cleanNote = adminNote == null ? "" : adminNote.trim();

        requireAdmin(new Callback<User>() {
            @Override
            public void onSuccess(final User admin) {
                if (!hideTarget && !suspendAuthor) {
                    commitModerationBatch(report, status, cleanNote, admin.getUserId(),
                            null, null, false, null, cb);
                    return;
                }

                final DocumentReference targetRef = resolveTargetRef(report.getTargetType(), report.getTargetId());
                if (targetRef == null) {
                    cb.onError(report.isMessage()
                            ? "Cannot locate this message because the report does not include its chat/group path."
                            : "Cannot locate the reported content.");
                    return;
                }

                targetRef.get()
                        .addOnSuccessListener(targetDoc -> {
                            if (!targetDoc.exists()) {
                                cb.onError("The reported content no longer exists.");
                                return;
                            }
                            String authorId = extractAuthorId(report.getTargetType(), targetDoc);
                            if (suspendAuthor) {
                                if (authorId.isEmpty()) {
                                    cb.onError("Cannot suspend author because the author ID is missing.");
                                    return;
                                }
                                if (authorId.equals(admin.getUserId())) {
                                    cb.onError("You cannot suspend your own account.");
                                    return;
                                }
                            }

                            checkAuthorAndParentThenCommit(
                                    report, status, cleanNote, admin.getUserId(),
                                    targetRef, targetDoc, hideTarget, suspendAuthor, authorId, cb);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "executeReportAction target load failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    private void checkAuthorAndParentThenCommit(final Report report, final ReportStatus status,
                                                final String adminNote, final String adminUid,
                                                final DocumentReference targetRef,
                                                final DocumentSnapshot targetDoc,
                                                final boolean hideTarget,
                                                final boolean suspendAuthor,
                                                final String authorId,
                                                final Callback<Void> cb) {
        if (!suspendAuthor) {
            checkParentMessageAndCommit(report, status, adminNote, adminUid,
                    targetRef, targetDoc, hideTarget, null, cb);
            return;
        }
        db.collection("users").document(authorId).get()
                .addOnSuccessListener(authorDoc -> {
                    if (!authorDoc.exists()) {
                        cb.onError("Author account could not be found.");
                        return;
                    }
                    if ("ADMIN".equalsIgnoreCase(authorDoc.getString("role"))) {
                        cb.onError("Administrator accounts cannot be suspended.");
                        return;
                    }
                    checkParentMessageAndCommit(report, status, adminNote, adminUid,
                            targetRef, targetDoc, hideTarget, authorDoc.getReference(), cb);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "executeReportAction author load failed", e);
                    cb.onError(AuthController.friendlyError(e));
                });
    }

    private void checkParentMessageAndCommit(final Report report, final ReportStatus status,
                                             final String adminNote, final String adminUid,
                                             final DocumentReference targetRef,
                                             final DocumentSnapshot targetDoc,
                                             final boolean hideTarget,
                                             final DocumentReference authorRef,
                                             final Callback<Void> cb) {
        if (!hideTarget || !report.isMessage()) {
            commitModerationBatch(report, status, adminNote, adminUid,
                    targetRef, null, false, authorRef, cb);
            return;
        }
        final DocumentReference parentConv = parentConversationRef(targetRef);
        if (parentConv == null) {
            commitModerationBatch(report, status, adminNote, adminUid,
                    targetRef, null, false, authorRef, cb);
            return;
        }
        final String msgText = targetDoc.getString("text");
        final String msgSenderId = targetDoc.getString("senderId");
        parentConv.get()
                .addOnSuccessListener(convDoc -> {
                    boolean matchesLast = convDoc.exists()
                            && msgText != null
                            && msgText.equals(convDoc.getString("lastMessage"))
                            && Objects.equals(msgSenderId, convDoc.getString("lastSenderId"));
                    commitModerationBatch(report, status, adminNote, adminUid,
                            targetRef, parentConv, matchesLast, authorRef, cb);
                })
                .addOnFailureListener(e ->
                        commitModerationBatch(report, status, adminNote, adminUid,
                                targetRef, null, false, authorRef, cb));
    }

    private void commitModerationBatch(final Report report, final ReportStatus status,
                                       final String adminNote, final String adminUid,
                                       final DocumentReference targetRef,
                                       final DocumentReference parentConvRef,
                                       final boolean sanitizeParentPreview,
                                       final DocumentReference authorRef,
                                       final Callback<Void> cb) {
        WriteBatch batch = db.batch();

        DocumentReference reportRef = db.collection("reports").document(report.getReportId());
        Map<String, Object> reportUpdate = new HashMap<>();
        reportUpdate.put("status", status.name());
        reportUpdate.put("adminNote", adminNote);
        reportUpdate.put("reviewedBy", adminUid);
        reportUpdate.put("reviewedAt", FieldValue.serverTimestamp());
        batch.update(reportRef, reportUpdate);

        if (targetRef != null) {
            batch.update(targetRef, "hidden", true);
        }
        if (parentConvRef != null && sanitizeParentPreview) {
            batch.update(parentConvRef,
                    "lastMessage", "[Message removed]",
                    "lastSenderName", "");
        }
        if (authorRef != null) {
            batch.update(authorRef, "accountStatus", AccountStatus.SUSPENDED.name());
        }

        batch.commit()
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "commitModerationBatch failed", e);
                    cb.onError(AuthController.friendlyError(e));
                });
    }

    // ---------- Helpers ----------

    private void requireAdmin(final Callback<User> cb) {
        AuthController.getInstance().loadCurrentUser(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                boolean isAdmin = user instanceof Administrator || "ADMIN".equals(user.getRole());
                if (!isAdmin || !user.getState().canBrowse()) {
                    cb.onError("Administrator access required.");
                    return;
                }
                cb.onSuccess(user);
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    private DocumentReference resolveTargetRef(String targetType, String targetId) {
        if (targetId == null || targetId.trim().isEmpty()) return null;
        String cleanId = targetId.trim();
        if (Report.TYPE_QUESTION.equals(targetType)) {
            return cleanId.contains("/") ? db.document(cleanId) : db.collection("questions").document(cleanId);
        }
        if (Report.TYPE_ANSWER.equals(targetType)) {
            return cleanId.contains("/") ? db.document(cleanId) : db.collection("answers").document(cleanId);
        }
        if (Report.TYPE_MESSAGE.equals(targetType)) {
            // ChatController stores groups/{id}/messages/{msgId} or chats/{id}/messages/{msgId}.
            if (cleanId.contains("/messages/")) {
                return db.document(cleanId);
            }
            return null;
        }
        return null;
    }

    private static DocumentReference parentConversationRef(DocumentReference messageRef) {
        if (messageRef == null || messageRef.getParent() == null) return null;
        return messageRef.getParent().getParent();
    }

    private static String extractAuthorId(String targetType, DocumentSnapshot doc) {
        if (Report.TYPE_MESSAGE.equals(targetType)) {
            String s = doc.getString("senderId");
            return s == null ? "" : s;
        }
        String a = doc.getString("authorId");
        return a == null ? "" : a;
    }
}
