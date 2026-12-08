package com.dastak.app.controller;

import com.dastak.app.model.Student;
import com.dastak.app.model.User;
import com.dastak.app.model.UserMapper;
import com.dastak.app.model.VerificationStatus;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CONTROL - profile and verification submission.
 * Used by: ProfileScreen (Profile, Edit Profile, Upload Student ID, Verification Status).
 */
public class ProfileController {
    // Class diagram attribute maxFileSizeMB. A Firestore document is limited to about 1 MB,
    // and Base64 adds one third, so the photo is compressed to 0.5 MB.
    public static final int MAX_FILE_BYTES = 500 * 1024;

    private static ProfileController instance;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    private ProfileController() { }

    public static synchronized ProfileController getInstance() {
        if (instance == null) instance = new ProfileController();
        return instance;
    }

    public String getCurrentUserId() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getUid();
    }

    /** Class diagram: getProfile(userId): Student. Works for your own and other students' profiles. */
    public void getProfile(final String userId, final Callback<Student> cb) {
        db.collection("users").document(userId).get()
                .addOnSuccessListener((DocumentSnapshot doc) -> {
                    if (!doc.exists()) { cb.onError("This profile could not be found."); return; }
                    FirebaseUser me = auth.getCurrentUser();
                    String email = (me != null && me.getUid().equals(userId)) ? me.getEmail() : null;
                    User user = UserMapper.fromDocument(doc, email);
                    if (user instanceof Student) cb.onSuccess((Student) user);
                    else cb.onError("This profile is not available.");
                })
                .addOnFailureListener(e -> cb.onError(AuthController.friendlyError(e)));
    }

    /** Class diagram: getVerificationStatus(studentId): VerificationStatus. */
    public void getVerificationStatus(String studentId, final Callback<VerificationStatus> cb) {
        getProfile(studentId, new Callback<Student>() {
            @Override public void onSuccess(Student s) { cb.onSuccess(s.getVerificationStatus()); }
            @Override public void onError(String message) { cb.onError(message); }
        });
    }

    /** Class diagram: updateProfile(userId, degree, year, hometown, interests). */
    public void updateProfile(String userId, String degree, int year, String hometown,
                              List<String> interests, final Callback<Void> cb) {
        Map<String, Object> update = new HashMap<>();
        update.put("degreeProgram", degree);
        update.put("yearOfStudy", year);
        update.put("hometown", hometown);
        update.put("interests", interests);
        db.collection("users").document(userId).update(update)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(AuthController.friendlyError(e)));
    }

    /**
     * Class diagram: submitVerification(studentId, evidence): VerificationRequest.
     * Writes three documents in one batch: the request (what the admin sees in the list),
     * the evidence (the photo as Base64, read only when the admin opens the request),
     * and the student's own status (PENDING).
     */
    public void submitVerification(Student student, String email, String imageBase64,
                                   final Callback<Void> cb) {
        if (imageBase64 == null || imageBase64.length() > 900_000) {
            cb.onError("The photo is too large. Please take a new one.");
            return;
        }
        String uid = student.getUserId();
        DocumentReference requestRef = db.collection("verificationRequests").document();
        String requestId = requestRef.getId();

        Map<String, Object> request = new HashMap<>();
        request.put("studentId", uid);
        request.put("studentName", student.getFullName());
        request.put("universityName", student.getUniversityName());
        request.put("email", email == null ? "" : email);
        request.put("method", "STUDENT_ID");
        request.put("status", "PENDING");
        request.put("rejectionReason", "");
        request.put("submittedAt", FieldValue.serverTimestamp());
        request.put("evidenceId", requestId);

        Map<String, Object> evidence = new HashMap<>();
        evidence.put("studentId", uid);
        evidence.put("imageBase64", imageBase64);
        evidence.put("createdAt", FieldValue.serverTimestamp());

        Map<String, Object> userUpdate = new HashMap<>();
        userUpdate.put("verificationStatus", VerificationStatus.PENDING.name());
        userUpdate.put("rejectionReason", "");

        WriteBatch batch = db.batch();
        batch.set(requestRef, request);
        batch.set(db.collection("verificationEvidence").document(requestId), evidence);
        batch.update(db.collection("users").document(uid), userUpdate);
        batch.commit()
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(AuthController.friendlyError(e)));
    }
}
