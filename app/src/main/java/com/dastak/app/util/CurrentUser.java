package com.dastak.app.util;

import com.dastak.app.model.Student;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Small cache of the signed-in student's own data (name, verified or not).
 * Both controllers use it to block unverified students from joining and chatting.
 * A: call CurrentUser.clear() when the student logs out.
 */
public class CurrentUser {
    public String uid;
    public String fullName;
    public boolean verified;

    private static CurrentUser cache;

    public static String uid() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        return u == null ? null : u.getUid();
    }

    public static void clear() {
        cache = null;
    }

    public static void load(final Callback<CurrentUser> cb) {
        final String uid = uid();
        if (uid == null) {
            cb.onError("You are not signed in.");
            return;
        }
        // Only reuse the cache once verified, so a newly approved student is picked up.
        if (cache != null && uid.equals(cache.uid) && cache.verified) {
            cb.onSuccess(cache);
            return;
        }
        FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener(d -> {
                    Student s = Student.fromDoc(d);
                    CurrentUser me = new CurrentUser();
                    me.uid = uid;
                    me.fullName = s.getFullName();
                    me.verified = s.isVerified();
                    cache = me;
                    cb.onSuccess(me);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }
}
