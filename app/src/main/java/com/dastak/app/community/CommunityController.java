package com.dastak.app.community;

import com.dastak.app.model.Group;
import com.dastak.app.model.Student;
import com.dastak.app.model.VerificationStatus;
import com.dastak.app.util.Callback;
import com.dastak.app.util.CurrentUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Control class for groups and student search (Member B).
 * Firestore: groups/{id} { name, type, description, location, country, matchKey,
 *            memberCount, memberIds[], createdAt }
 */
public class CommunityController {
    private static CommunityController instance;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private CommunityController() { }

    public static synchronized CommunityController getInstance() {
        if (instance == null) instance = new CommunityController();
        return instance;
    }

    // ---------- groups ----------

    /** typeFilter: "city", "university", "interest" or null for all groups. */
    public void getGroups(final String typeFilter, final Callback<List<Group>> cb) {
        db.collection("groups").get()
                .addOnSuccessListener(snap -> {
                    List<Group> out = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Group g = Group.fromDoc(d);
                        if (typeFilter == null || typeFilter.equals(g.type)) out.add(g);
                    }
                    Collections.sort(out, (a, b) -> safe(a.name).compareToIgnoreCase(safe(b.name)));
                    cb.onSuccess(out);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void getGroup(String groupId, final Callback<Group> cb) {
        db.collection("groups").document(groupId).get()
                .addOnSuccessListener(d -> {
                    if (d.exists()) cb.onSuccess(Group.fromDoc(d));
                    else cb.onError("This group no longer exists.");
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void joinGroup(final String groupId, final Callback<Void> cb) {
        CurrentUser.load(new Callback<CurrentUser>() {
            @Override
            public void onSuccess(CurrentUser me) {
                if (!me.state.canJoinGroup()) {
                    cb.onError(me.state.message());
                    return;
                }
                db.collection("groups").document(groupId)
                        .update("memberIds", FieldValue.arrayUnion(me.uid),
                                "memberCount", FieldValue.increment(1))
                        .addOnSuccessListener(v -> cb.onSuccess(null))
                        .addOnFailureListener(e -> cb.onError(e.getMessage()));
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    public void leaveGroup(String groupId, final Callback<Void> cb) {
        String uid = CurrentUser.uid();
        if (uid == null) {
            cb.onError("You are not signed in.");
            return;
        }
        db.collection("groups").document(groupId)
                .update("memberIds", FieldValue.arrayRemove(uid),
                        "memberCount", FieldValue.increment(-1))
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    /**
     * Admin only (called from A's Admin Dashboard "Create Group" screen).
     * matchKey is the value used by autoJoinDefaultGroups: the city name for a city
     * group, the university name for a university group. Pass null to use location/name.
     */
    public void createGroup(String name, String type, String description, String location,
                            String country, String matchKey, final Callback<String> cb) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("type", type);
        data.put("description", description);
        data.put("location", location);
        data.put("country", country);
        String key = matchKey != null ? matchKey
                : (Group.TYPE_CITY.equals(type) && location != null ? location : name);
        data.put("matchKey", key);
        data.put("memberCount", 0);
        data.put("memberIds", new ArrayList<String>());
        data.put("createdAt", FieldValue.serverTimestamp());
        db.collection("groups").add(data)
                .addOnSuccessListener(ref -> cb.onSuccess(ref.getId()))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    /**
     * Called by A's ModerationController.reviewVerification when an admin approves a student.
     * Adds the student to the city group and the university group that match their profile.
     */
    public void autoJoinDefaultGroups(final String uid, final String city, final String university,
                                      final Callback<Void> cb) {
        db.collection("groups").whereEqualTo("type", Group.TYPE_CITY)
                .whereEqualTo("matchKey", city).get()
                .addOnSuccessListener(citySnap ->
                        db.collection("groups").whereEqualTo("type", Group.TYPE_UNIVERSITY)
                                .whereEqualTo("matchKey", university).get()
                                .addOnSuccessListener(uniSnap -> {
                                    WriteBatch batch = db.batch();
                                    for (DocumentSnapshot d : citySnap.getDocuments()) addMember(batch, d, uid);
                                    for (DocumentSnapshot d : uniSnap.getDocuments()) addMember(batch, d, uid);
                                    batch.commit()
                                            .addOnSuccessListener(v -> cb.onSuccess(null))
                                            .addOnFailureListener(e -> cb.onError(e.getMessage()));
                                })
                                .addOnFailureListener(e -> cb.onError(e.getMessage())))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    private void addMember(WriteBatch batch, DocumentSnapshot groupDoc, String uid) {
        Group g = Group.fromDoc(groupDoc);
        if (g.isMember(uid)) return;
        batch.update(groupDoc.getReference(),
                "memberIds", FieldValue.arrayUnion(uid),
                "memberCount", FieldValue.increment(1));
    }

    // ---------- students ----------

    /**
     * Searches verified students. Empty fields are ignored. Matching is case-insensitive and
     * done on the device, because Firestore equality queries are case-sensitive.
     */
    public void searchStudents(final String hometown, final String city, final String interest,
                               final Callback<List<Student>> cb) {
        final String me = CurrentUser.uid();
        db.collection("users").whereEqualTo("verificationStatus", VerificationStatus.VERIFIED.name()).limit(300).get()
                .addOnSuccessListener(snap -> {
                    List<Student> out = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        if (d.getId().equals(me)) continue;
                        Student s = Student.fromDoc(d);
                        if (!s.getState().canJoinGroup()) continue;
                        if (!containsIgnoreCase(s.getHometown(), hometown)) continue;
                        if (!containsIgnoreCase(s.getCity(), city)) continue;
                        if (!hasInterest(s, interest)) continue;
                        out.add(s);
                    }
                    cb.onSuccess(out);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    /** TODO: swap for A's ProfileController.getProfile once it exists. */
    public void getStudentProfile(String uid, final Callback<Student> cb) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(d -> {
                    if (d.exists()) cb.onSuccess(Student.fromDoc(d));
                    else cb.onError("This student could not be found.");
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    // ---------- helpers ----------

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static boolean containsIgnoreCase(String value, String query) {
        if (query == null || query.trim().isEmpty()) return true;
        if (value == null) return false;
        return value.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT));
    }

    private static boolean hasInterest(Student s, String interest) {
        if (interest == null || interest.trim().isEmpty()) return true;
        for (String i : s.getInterests()) {
            if (i != null && i.equalsIgnoreCase(interest.trim())) return true;
        }
        return false;
    }
}
