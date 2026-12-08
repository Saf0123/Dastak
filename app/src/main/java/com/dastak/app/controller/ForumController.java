package com.dastak.app.controller;

import android.util.Log;

import com.dastak.app.model.Answer;
import com.dastak.app.model.Question;
import com.dastak.app.model.Student;
import com.dastak.app.model.Topics;
import com.dastak.app.model.User;
import com.dastak.app.state.AccountState;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * CONTROL - Q&A questions, answers, upvotes, acceptances, and post reports.
 * Single-field Firestore queries only (no composite index required); sorting and text/topic
 * filtering happen on device.
 */
public class ForumController {
    private static final String TAG = "DastakForum";
    private static final int FETCH_LIMIT = 100;
    private static final int RESULT_LIMIT = 50;

    private static ForumController instance;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private ForumController() { }

    public static synchronized ForumController getInstance() {
        if (instance == null) instance = new ForumController();
        return instance;
    }

    public void searchQuestions(final String query, final String topic, final String country,
                                final Callback<List<Question>> cb) {
        final String cleanCountry = country == null ? "" : country.trim();
        Query ref = db.collection("questions");
        if (!cleanCountry.isEmpty()) {
            ref = ref.whereEqualTo("country", cleanCountry);
        }
        ref.limit(FETCH_LIMIT).get()
                .addOnSuccessListener(snap -> {
                    List<Question> out = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Question q = Question.fromDoc(d);
                        if (q.isHidden()) continue;
                        if (!matchesTopic(q, topic)) continue;
                        if (!matchesQuery(q, query)) continue;
                        out.add(q);
                    }
                    Collections.sort(out, (a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
                    if (out.size() > RESULT_LIMIT) {
                        out = new ArrayList<>(out.subList(0, RESULT_LIMIT));
                    }
                    cb.onSuccess(out);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "searchQuestions failed", e);
                    cb.onError(AuthController.friendlyError(e));
                });
    }

    public void getQuestion(String id, final Callback<Question> cb) {
        if (id == null || id.trim().isEmpty()) {
            cb.onError("Question not found.");
            return;
        }
        db.collection("questions").document(id).get()
                .addOnSuccessListener(d -> {
                    if (!d.exists()) {
                        cb.onError("This question no longer exists.");
                        return;
                    }
                    Question q = Question.fromDoc(d);
                    if (q.isHidden()) {
                        cb.onError("This question is unavailable.");
                        return;
                    }
                    cb.onSuccess(q);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "getQuestion failed", e);
                    cb.onError(AuthController.friendlyError(e));
                });
    }

    public void getAnswers(String questionId, final Callback<List<Answer>> cb) {
        if (questionId == null || questionId.trim().isEmpty()) {
            cb.onError("Question not found.");
            return;
        }
        db.collection("answers").whereEqualTo("questionId", questionId).get()
                .addOnSuccessListener(snap -> {
                    List<Answer> out = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Answer a = Answer.fromDoc(d);
                        if (!a.isHidden()) out.add(a);
                    }
                    cb.onSuccess(out);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "getAnswers failed", e);
                    cb.onError(AuthController.friendlyError(e));
                });
    }

    public void postQuestion(final String title, final String details, final List<String> topics,
                             final Callback<Question> cb) {
        final String cleanTitle = title == null ? "" : title.trim();
        final String cleanDetails = details == null ? "" : details.trim();
        if (cleanTitle.length() < 8) {
            cb.onError("Please write a clearer question title (at least 8 characters).");
            return;
        }
        final List<String> cleanTopics = normalizeTopics(topics);
        if (cleanTopics.isEmpty()) {
            cb.onError("Select at least 1 topic.");
            return;
        }
        if (cleanTopics.size() > Question.MAX_TOPICS) {
            cb.onError("Select at most " + Question.MAX_TOPICS + " topics.");
            return;
        }

        requireState(AccountState::canPostQuestion, new Callback<Student>() {
            @Override
            public void onSuccess(Student student) {
                Map<String, Object> data = new HashMap<>();
                data.put("title", cleanTitle);
                data.put("details", cleanDetails);
                data.put("topics", cleanTopics);
                data.put("country", student.getCountry());
                data.put("authorId", student.getUserId());
                data.put("authorName", student.getFullName());
                data.put("createdAt", FieldValue.serverTimestamp());
                data.put("answerCount", 0L);
                data.put("resolved", false);
                data.put("acceptedAnswerId", "");
                data.put("hidden", false);

                db.collection("questions").add(data)
                        .addOnSuccessListener(ref -> cb.onSuccess(new Question(
                                ref.getId(), cleanTitle, cleanDetails, cleanTopics,
                                student.getCountry(), student.getUserId(), student.getFullName(),
                                new Date(), 0L, false, "", false)))
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "postQuestion failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    public void postAnswer(final String questionId, final String text, final Callback<Answer> cb) {
        final String cleanText = text == null ? "" : text.trim();
        if (cleanText.isEmpty()) {
            cb.onError("Write an answer first.");
            return;
        }
        requireState(AccountState::canAnswer, new Callback<Student>() {
            @Override
            public void onSuccess(Student student) {
                DocumentReference answerRef = db.collection("answers").document();
                DocumentReference questionRef = db.collection("questions").document(questionId);

                Map<String, Object> data = new HashMap<>();
                data.put("questionId", questionId);
                data.put("authorId", student.getUserId());
                data.put("authorName", student.getFullName());
                data.put("authorVerified", student.isVerified());
                data.put("text", cleanText);
                data.put("createdAt", FieldValue.serverTimestamp());
                data.put("upvotes", 0L);
                data.put("upvotedBy", new ArrayList<String>());
                data.put("accepted", false);
                data.put("hidden", false);

                WriteBatch batch = db.batch();
                batch.set(answerRef, data);
                batch.update(questionRef, "answerCount", FieldValue.increment(1));
                batch.commit()
                        .addOnSuccessListener(v -> cb.onSuccess(new Answer(
                                answerRef.getId(), questionId, student.getUserId(),
                                student.getFullName(), student.isVerified(), cleanText,
                                new Date(), 0L, new ArrayList<>(), false, false)))
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "postAnswer failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    @SuppressWarnings("unchecked")
    public void upvoteAnswer(final String answerId, final Callback<Void> cb) {
        requireState(AccountState::canAnswer, new Callback<Student>() {
            @Override
            public void onSuccess(Student student) {
                final String uid = student.getUserId();
                final DocumentReference answerRef = db.collection("answers").document(answerId);
                db.runTransaction(tx -> {
                    DocumentSnapshot snap = tx.get(answerRef);
                    if (!snap.exists()) return null;
                    List<String> raw = (List<String>) snap.get("upvotedBy");
                    List<String> voters = raw == null ? new ArrayList<>() : new ArrayList<>(raw);
                    if (voters.contains(uid)) return null;
                    voters.add(uid);
                    Long current = snap.getLong("upvotes");
                    long next = (current == null ? 0L : current) + 1L;
                    tx.update(answerRef, "upvotedBy", voters, "upvotes", next);
                    return null;
                }).addOnSuccessListener(v -> cb.onSuccess(null))
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "upvoteAnswer failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    public void acceptAnswer(final String questionId, final String answerId, final Callback<Void> cb) {
        requireState(AccountState::canAnswer, new Callback<Student>() {
            @Override
            public void onSuccess(Student student) {
                final DocumentReference questionRef = db.collection("questions").document(questionId);
                final DocumentReference answerRef = db.collection("answers").document(answerId);
                questionRef.get()
                        .addOnSuccessListener(qSnap -> {
                            if (!qSnap.exists()) {
                                cb.onError("This question no longer exists.");
                                return;
                            }
                            Question q = Question.fromDoc(qSnap);
                            if (!student.getUserId().equals(q.getAuthorId())) {
                                cb.onError("Only the question author can accept an answer.");
                                return;
                            }
                            WriteBatch batch = db.batch();
                            if (!q.getAcceptedAnswerId().isEmpty()
                                    && !q.getAcceptedAnswerId().equals(answerId)) {
                                batch.update(db.collection("answers").document(q.getAcceptedAnswerId()),
                                        "accepted", false);
                            }
                            batch.update(questionRef,
                                    "resolved", true,
                                    "acceptedAnswerId", answerId);
                            batch.update(answerRef, "accepted", true);
                            batch.commit()
                                    .addOnSuccessListener(v -> cb.onSuccess(null))
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "acceptAnswer batch failed", e);
                                        cb.onError(AuthController.friendlyError(e));
                                    });
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "acceptAnswer load failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    public void submitReport(final String targetType, final String targetId, final String reason,
                             final String contentPreview, final Callback<Void> cb) {
        requireState(AccountState::canReport, new Callback<Student>() {
            @Override
            public void onSuccess(Student student) {
                String preview = contentPreview == null ? "" : contentPreview.trim();
                if (preview.length() > 120) preview = preview.substring(0, 117) + "...";

                Map<String, Object> report = new HashMap<>();
                report.put("reporterId", student.getUserId());
                report.put("targetType", targetType == null ? "QUESTION" : targetType.toUpperCase(Locale.ROOT));
                report.put("targetId", targetId);
                report.put("reason", reason);
                report.put("status", "OPEN");
                report.put("createdAt", FieldValue.serverTimestamp());
                report.put("contentPreview", preview);

                db.collection("reports").add(report)
                        .addOnSuccessListener(r -> cb.onSuccess(null))
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "submitReport failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    private interface StateCheck {
        boolean allows(AccountState state);
    }

    private void requireState(final StateCheck check, final Callback<Student> cb) {
        AuthController.getInstance().loadCurrentUser(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!(user instanceof Student)) {
                    cb.onError("Only students can perform this action.");
                    return;
                }
                Student s = (Student) user;
                AccountState state = s.getState();
                if (!check.allows(state)) {
                    cb.onError(state.message());
                    return;
                }
                cb.onSuccess(s);
            }

            @Override
            public void onError(String message) {
                Log.e(TAG, "requireState failed: " + message);
                cb.onError(message);
            }
        });
    }

    private static List<String> normalizeTopics(List<String> topics) {
        List<String> out = new ArrayList<>();
        if (topics == null) return out;
        for (String t : topics) {
            if (t == null || t.trim().isEmpty()) continue;
            String norm = Topics.normalize(t);
            if (!out.contains(norm)) out.add(norm);
        }
        return out;
    }

    private static boolean matchesTopic(Question q, String topic) {
        if (topic == null || topic.trim().isEmpty()
                || Topics.ALL.equalsIgnoreCase(topic.trim())) {
            return true;
        }
        return q.getTopics().contains(Topics.normalize(topic));
    }

    private static boolean matchesQuery(Question q, String query) {
        if (query == null || query.trim().isEmpty()) return true;
        String needle = query.trim().toLowerCase(Locale.ROOT);
        return q.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                || q.getDetails().toLowerCase(Locale.ROOT).contains(needle);
    }
}
