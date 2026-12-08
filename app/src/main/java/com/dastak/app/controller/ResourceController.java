package com.dastak.app.controller;

import android.util.Log;

import com.dastak.app.model.ResourceArticle;
import com.dastak.app.model.Topics;
import com.dastak.app.model.User;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * CONTROL / REAL SUBJECT - Resource guides read & admin publishing.
 * Single-field country query only (no composite index); category/search filtering runs on device.
 */
public class ResourceController implements ResourceRepository {
    private static final String TAG = "DastakResource";
    private static ResourceController instance;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private ResourceController() { }

    public static synchronized ResourceController getInstance() {
        if (instance == null) instance = new ResourceController();
        return instance;
    }

    @Override
    public void searchArticles(final String query, final String category, final String country,
                               final Callback<List<ResourceArticle>> cb) {
        final String cleanCountry = country == null ? "" : country.trim();
        Query ref = db.collection("resourceArticles");
        if (!cleanCountry.isEmpty()) {
            ref = ref.whereEqualTo("country", cleanCountry);
        }
        ref.get()
                .addOnSuccessListener(snap -> {
                    List<ResourceArticle> out = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        ResourceArticle a = ResourceArticle.fromDoc(d);
                        if (matchesCategory(a, category) && matchesQuery(a, query)) {
                            out.add(a);
                        }
                    }
                    Collections.sort(out, (a, b) -> b.getLastReviewed().compareTo(a.getLastReviewed()));
                    cb.onSuccess(out);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "searchArticles failed", e);
                    cb.onError(AuthController.friendlyError(e));
                });
    }

    @Override
    public void getArticle(String id, final Callback<ResourceArticle> cb) {
        if (id == null || id.trim().isEmpty()) {
            cb.onError("Guide not found.");
            return;
        }
        db.collection("resourceArticles").document(id).get()
                .addOnSuccessListener(d -> {
                    if (!d.exists()) {
                        cb.onError("This guide no longer exists.");
                        return;
                    }
                    cb.onSuccess(ResourceArticle.fromDoc(d));
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "getArticle failed", e);
                    cb.onError(AuthController.friendlyError(e));
                });
    }

    public void publishArticle(final String title, final String category, final String country,
                               final String content, final Callback<ResourceArticle> cb) {
        final String t = title == null ? "" : title.trim();
        final String c = content == null ? "" : content.trim();
        final String cnt = country == null ? "" : country.trim();
        final String cat = Topics.normalize(category);

        if (t.length() < 4) {
            cb.onError("Enter an article title (at least 4 characters).");
            return;
        }
        if (cnt.isEmpty()) {
            cb.onError("Select a country.");
            return;
        }
        if (c.length() < 20) {
            cb.onError("Write at least 20 characters of content.");
            return;
        }

        AuthController.getInstance().loadCurrentUser(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!"ADMIN".equals(user.getRole())) {
                    cb.onError("Only administrators can publish articles.");
                    return;
                }
                final String summary = c.length() > 110 ? c.substring(0, 107).trim() + "..." : c;
                Map<String, Object> data = new HashMap<>();
                data.put("title", t);
                data.put("summary", summary);
                data.put("category", cat);
                data.put("country", cnt);
                data.put("steps", new ArrayList<String>());
                data.put("content", c);
                data.put("lastReviewed", FieldValue.serverTimestamp());
                data.put("authorId", user.getUserId());

                db.collection("resourceArticles").add(data)
                        .addOnSuccessListener(ref -> {
                            CachingResourceProxy.getInstance().invalidate();
                            cb.onSuccess(new ResourceArticle(
                                    ref.getId(), t, summary, cat, cnt,
                                    new ArrayList<>(), c, new Date(), user.getUserId()));
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "publishArticle failed", e);
                            cb.onError(AuthController.friendlyError(e));
                        });
            }

            @Override
            public void onError(String message) {
                Log.e(TAG, "publishArticle auth failed: " + message);
                cb.onError(message);
            }
        });
    }

    /** Whole months since lastReviewed; > 12 means "May be outdated". */
    public static int articleReviewMonths(Date lastReviewed) {
        if (lastReviewed == null) return 0;
        Calendar now = Calendar.getInstance();
        Calendar rev = Calendar.getInstance();
        rev.setTime(lastReviewed);
        int months = (now.get(Calendar.YEAR) - rev.get(Calendar.YEAR)) * 12
                + (now.get(Calendar.MONTH) - rev.get(Calendar.MONTH));
        if (now.get(Calendar.DAY_OF_MONTH) < rev.get(Calendar.DAY_OF_MONTH)) months--;
        return Math.max(0, months);
    }

    public int articleReviewMonths(ResourceArticle article) {
        return article == null ? 0 : articleReviewMonths(article.getLastReviewed());
    }

    public static boolean matchesCategory(ResourceArticle a, String category) {
        if (category == null || category.trim().isEmpty()
                || Topics.ALL.equalsIgnoreCase(category.trim())) {
            return true;
        }
        return Topics.normalize(category).equals(a.getCategory());
    }

    public static boolean matchesQuery(ResourceArticle a, String query) {
        if (query == null || query.trim().isEmpty()) return true;
        String q = query.trim().toLowerCase(Locale.ROOT);
        return a.getTitle().toLowerCase(Locale.ROOT).contains(q)
                || a.getSummary().toLowerCase(Locale.ROOT).contains(q)
                || a.getContent().toLowerCase(Locale.ROOT).contains(q);
    }
}
