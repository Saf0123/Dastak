package com.dastak.app.controller;

import android.util.Log;

import com.dastak.app.community.CommunityController;
import com.dastak.app.model.Student;
import com.dastak.app.model.StudyStatus;
import com.dastak.app.model.University;
import com.dastak.app.model.User;
import com.dastak.app.model.UserMapper;
import com.dastak.app.model.VerificationStatus;
import com.dastak.app.model.AccountStatus;
import com.dastak.app.util.CurrentUser;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CONTROL - registration, login, logout and password reset.
 * Used by: AuthScreen (Splash, Login, Register and Forgot Password activities).
 */
public class AuthController {
    // Class diagram attribute maxLoginAttempts (Firebase also rate-limits on the server).
    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final long LOCK_MILLIS = 5 * 60 * 1000L;

    private static AuthController instance;

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private int failedAttempts = 0;
    private long lockedUntil = 0;

    private AuthController() { }

    public static synchronized AuthController getInstance() {
        if (instance == null) instance = new AuthController();
        return instance;
    }

    public boolean isLoggedIn() { return auth.getCurrentUser() != null; }

    public FirebaseUser getFirebaseUser() { return auth.getCurrentUser(); }

    /** Universities for the Register dropdown. */
    public void getUniversities(final Callback<List<University>> cb) {
        db.collection("universities").orderBy("name").get()
                .addOnSuccessListener((QuerySnapshot snap) -> {
                    List<University> list = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        list.add(new University(d.getId(), d.getString("name"), d.getString("city"),
                                d.getString("country"), d.getString("emailDomain")));
                    }
                    cb.onSuccess(list);
                })
                .addOnFailureListener(e -> cb.onError(friendlyError(e)));
    }

    /** Class diagram: registerStudent(fullName, email, password, universityId): Student. */
    public void registerStudent(final String fullName, final String email, String password,
                                final University university, final Callback<Student> cb) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    final FirebaseUser firebaseUser = result.getUser();
                    if (firebaseUser == null) { cb.onError("Could not create the account."); return; }

                    Map<String, Object> data = new HashMap<>();
                    data.put("fullName", fullName);
                    data.put("role", "STUDENT");
                    data.put("accountStatus", AccountStatus.ACTIVE.name());
                    data.put("createdAt", FieldValue.serverTimestamp());
                    data.put("universityId", university.getUniversityId());
                    data.put("universityName", university.getName());
                    data.put("city", university.getCity());
                    data.put("country", university.getCountry());
                    data.put("hometown", "");
                    data.put("degreeProgram", "");
                    data.put("yearOfStudy", 0);
                    data.put("interests", new ArrayList<String>());
                    data.put("studyStatus", StudyStatus.CURRENTLY_ABROAD.name());
                    data.put("verificationStatus", VerificationStatus.UNVERIFIED.name());
                    data.put("rejectionReason", "");

                    db.collection("users").document(firebaseUser.getUid()).set(data)
                            .addOnSuccessListener(v -> cb.onSuccess(new Student(
                                    firebaseUser.getUid(), fullName, email, AccountStatus.ACTIVE,
                                    new Date(), university.getUniversityId(), university.getName(),
                                    university.getCity(), university.getCountry(), "", "", 0,
                                    new ArrayList<String>(), StudyStatus.CURRENTLY_ABROAD,
                                    VerificationStatus.UNVERIFIED, "")))
                            .addOnFailureListener(e -> {
                                // Do not leave a half-created account behind.
                                firebaseUser.delete().addOnFailureListener(delErr ->
                                        Log.e("Dastak", "Failed to roll back Auth user after Firestore profile write failed", delErr));
                                cb.onError(friendlyError(e));
                            });
                })
                .addOnFailureListener(e -> cb.onError(friendlyError(e)));
    }

    /** Class diagram: login(email, password): User. */
    public void login(String email, String password, final Callback<User> cb) {
        long now = System.currentTimeMillis();
        if (now < lockedUntil) {
            long minutes = Math.max(1, (lockedUntil - now) / 60000);
            cb.onError("Too many failed attempts. Try again in " + minutes + " min.");
            return;
        }
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    failedAttempts = 0;
                    loadCurrentUser(new Callback<User>() {
                        @Override public void onSuccess(User user) {
                            if (!user.isActive()) {
                                auth.signOut();
                                cb.onError("Your account has been suspended. Please contact support.");
                            } else {
                                cb.onSuccess(user);
                            }
                        }
                        @Override public void onError(String message) {
                            auth.signOut();
                            cb.onError(message);
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    failedAttempts++;
                    if (failedAttempts >= MAX_LOGIN_ATTEMPTS) {
                        failedAttempts = 0;
                        lockedUntil = System.currentTimeMillis() + LOCK_MILLIS;
                    }
                    cb.onError(friendlyError(e));
                });
    }

    public interface LoadUserCallback {
        void onSuccess(User user);
        void onProfileMissing();
        void onNetworkOrUnavailable();
        void onError(String message);
    }

    /** Loads the signed-in user's profile document (Student or Administrator). */
    public void loadCurrentUser(final Callback<User> cb) {
        final FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser == null) { cb.onError("You are not logged in."); return; }
        db.collection("users").document(firebaseUser.getUid()).get()
                .addOnSuccessListener((DocumentSnapshot doc) -> {
                    if (!doc.exists()) { cb.onError("Your profile could not be found."); return; }
                    cb.onSuccess(UserMapper.fromDocument(doc, firebaseUser.getEmail()));
                })
                .addOnFailureListener(e -> cb.onError(friendlyError(e)));
    }

    /** Splash-aware profile load that distinguishes network/unavailable errors from missing profiles. */
    public void loadCurrentUser(final LoadUserCallback cb) {
        final FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser == null) { cb.onProfileMissing(); return; }
        db.collection("users").document(firebaseUser.getUid()).get()
                .addOnSuccessListener((DocumentSnapshot doc) -> {
                    if (!doc.exists()) { cb.onProfileMissing(); return; }
                    cb.onSuccess(UserMapper.fromDocument(doc, firebaseUser.getEmail()));
                })
                .addOnFailureListener(e -> {
                    String msg = friendlyError(e);
                    if (isNetworkOrUnavailable(e)) cb.onNetworkOrUnavailable();
                    else cb.onError(msg);
                });
    }

    private static boolean isNetworkOrUnavailable(Exception e) {
        if (e instanceof FirebaseNetworkException) return true;
        return e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.UNAVAILABLE;
    }

    /** Sends a password reset link (Forgot Password screen). */
    public void requestPasswordReset(String email, final Callback<Void> cb) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(friendlyError(e)));
    }


    /** Loads one university document (needed for its e-mail domain). */
    public void getUniversity(String universityId, final Callback<University> cb) {
        db.collection("universities").document(universityId).get()
                .addOnSuccessListener((DocumentSnapshot d) -> {
                    if (!d.exists()) { cb.onError("University not found."); return; }
                    cb.onSuccess(new University(d.getId(), d.getString("name"), d.getString("city"),
                            d.getString("country"), d.getString("emailDomain")));
                })
                .addOnFailureListener(e -> cb.onError(friendlyError(e)));
    }

    /** Sends Firebase's verification link to the signed-in user's e-mail address. */
    public void sendVerificationEmail(final Callback<Void> cb) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) { cb.onError("You are not logged in."); return; }
        user.sendEmailVerification()
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(friendlyError(e)));
    }

    /**
     * Class diagram: verifyUniversityEmail(token). Firebase created and checks the token inside
     * the e-mail link; this method confirms it was clicked, checks the e-mail belongs to the
     * student's university, and then marks the student VERIFIED in Firestore.
     */
    public void verifyUniversityEmail(final Student student, final Callback<Void> cb) {
        verifyUniversityEmail(student, cb, null);
    }

    public void verifyUniversityEmail(final Student student, final Callback<Void> cb,
                                      final Callback<String> warningCb) {
        final FirebaseUser user = auth.getCurrentUser();
        if (user == null) { cb.onError("You are not logged in."); return; }
        user.reload()
                .addOnSuccessListener(v -> {
                    if (!user.isEmailVerified()) {
                        cb.onError("Your e-mail is not verified yet. Tap the link in the e-mail first.");
                        return;
                    }
                    getUniversity(student.getUniversityId(), new Callback<University>() {
                        @Override public void onSuccess(final University university) {
                            if (!university.isValidEmailDomain(user.getEmail())) {
                                cb.onError("This e-mail does not belong to " + university.getName() + ".");
                                return;
                            }
                            // The security rules read the e-mail_verified flag from the ID token,
                            // so force a refresh before writing.
                            user.getIdToken(true)
                                    .addOnSuccessListener(t -> markVerified(student, cb, warningCb))
                                    .addOnFailureListener(e -> cb.onError(friendlyError(e)));
                        }
                        @Override public void onError(String message) { cb.onError(message); }
                    });
                })
                .addOnFailureListener(e -> cb.onError(friendlyError(e)));
    }

    private void markVerified(final Student student, final Callback<Void> cb,
                              final Callback<String> warningCb) {
        Map<String, Object> update = new HashMap<>();
        update.put("verificationStatus", VerificationStatus.VERIFIED.name());
        update.put("rejectionReason", "");
        db.collection("users").document(student.getUserId()).update(update)
                .addOnSuccessListener(v -> {
                    CurrentUser.clear();
                    new CommunityController().autoJoinDefaultGroups(
                            student.getUserId(),
                            student.getCity(),
                            student.getUniversityName(),
                            new com.dastak.app.util.Callback<Void>() {
                                @Override public void onSuccess(Void result) {
                                    cb.onSuccess(null);
                                }
                                @Override public void onError(String message) {
                                    Log.w("Dastak", "autoJoinDefaultGroups failed after verification: " + message);
                                    if (warningCb != null) warningCb.onSuccess(message);
                                    cb.onSuccess(null);
                                }
                            });
                })
                .addOnFailureListener(e -> cb.onError(friendlyError(e)));
    }

    /** Class diagram: logout(userId). */
    public void logout() {
        CurrentUser.clear();
        auth.signOut();
    }

    /** Turns Firebase exceptions into short messages for the user. */
    public static String friendlyError(Exception e) {
        Log.e("Dastak", "friendlyError", e);
        if (e instanceof FirebaseAuthWeakPasswordException) return "That password is too weak. Use at least 8 characters.";
        if (e instanceof FirebaseAuthUserCollisionException) return "An account with this e-mail already exists.";
        if (e instanceof FirebaseAuthInvalidUserException) return "Incorrect e-mail or password.";
        if (e instanceof FirebaseAuthInvalidCredentialsException) return "Incorrect e-mail or password.";
        if (e instanceof FirebaseNetworkException) return "No internet connection. Please try again.";
        if (e instanceof FirebaseTooManyRequestsException) return "Too many attempts. Please wait a few minutes.";
        if (e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            return "You do not have permission to do that.";
        }
        return "Something went wrong. Please try again.";
    }
}
