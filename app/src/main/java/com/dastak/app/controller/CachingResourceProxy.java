package com.dastak.app.controller;

import com.dastak.app.model.ResourceArticle;
import com.dastak.app.model.Topics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * PROXY - wraps ResourceController with a 10-minute in-memory cache per country+category
 * so Resource Hub, Resource List, and Article Details avoid redundant Firestore reads.
 */
public class CachingResourceProxy implements ResourceRepository {
    private static final long TTL_MILLIS = 10 * 60 * 1000L;

    private static CachingResourceProxy instance;

    private static final class CacheEntry {
        final List<ResourceArticle> items;
        final long storedAt;

        CacheEntry(List<ResourceArticle> items, long storedAt) {
            this.items = items;
            this.storedAt = storedAt;
        }

        boolean isFresh(long now) {
            return (now - storedAt) < TTL_MILLIS;
        }
    }

    private final ResourceController realSubject = ResourceController.getInstance();
    private final Map<String, CacheEntry> listCache = new HashMap<>();
    private final Map<String, ResourceArticle> articleCache = new HashMap<>();
    private final Map<String, Long> articleTimes = new HashMap<>();

    private CachingResourceProxy() { }

    public static synchronized CachingResourceProxy getInstance() {
        if (instance == null) instance = new CachingResourceProxy();
        return instance;
    }

    public synchronized void invalidate() {
        listCache.clear();
        articleCache.clear();
        articleTimes.clear();
    }

    public void publishArticle(String title, String category, String country, String content,
                               final Callback<ResourceArticle> cb) {
        realSubject.publishArticle(title, category, country, content, new Callback<ResourceArticle>() {
            @Override
            public void onSuccess(ResourceArticle result) {
                invalidate();
                cb.onSuccess(result);
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    @Override
    public void searchArticles(final String query, final String category, final String country,
                               final Callback<List<ResourceArticle>> cb) {
        final String cleanCountry = country == null ? "" : country.trim();
        final String normCat = (category == null || category.trim().isEmpty()
                || Topics.ALL.equalsIgnoreCase(category.trim()))
                ? "" : Topics.normalize(category);
        final String exactKey = cacheKey(cleanCountry, normCat);
        final String countryAllKey = cacheKey(cleanCountry, "");
        final long now = System.currentTimeMillis();

        List<ResourceArticle> cachedBase = null;
        synchronized (this) {
            CacheEntry exact = listCache.get(exactKey);
            if (exact != null && exact.isFresh(now)) {
                cachedBase = exact.items;
            } else if (!normCat.isEmpty()) {
                CacheEntry allForCountry = listCache.get(countryAllKey);
                if (allForCountry != null && allForCountry.isFresh(now)) {
                    cachedBase = allForCountry.items;
                }
            }
        }

        if (cachedBase != null) {
            cb.onSuccess(filter(cachedBase, normCat, query));
            return;
        }

        realSubject.searchArticles("", normCat, cleanCountry, new Callback<List<ResourceArticle>>() {
            @Override
            public void onSuccess(List<ResourceArticle> result) {
                long t = System.currentTimeMillis();
                synchronized (CachingResourceProxy.this) {
                    listCache.put(exactKey, new CacheEntry(new ArrayList<>(result), t));
                    for (ResourceArticle a : result) {
                        articleCache.put(a.getArticleId(), a);
                        articleTimes.put(a.getArticleId(), t);
                    }
                }
                cb.onSuccess(filter(result, normCat, query));
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    @Override
    public void getArticle(final String id, final Callback<ResourceArticle> cb) {
        if (id == null || id.trim().isEmpty()) {
            cb.onError("Guide not found.");
            return;
        }
        long now = System.currentTimeMillis();
        synchronized (this) {
            ResourceArticle cached = articleCache.get(id);
            Long t = articleTimes.get(id);
            if (cached != null && t != null && (now - t) < TTL_MILLIS) {
                cb.onSuccess(cached);
                return;
            }
        }
        realSubject.getArticle(id, new Callback<ResourceArticle>() {
            @Override
            public void onSuccess(ResourceArticle article) {
                long t = System.currentTimeMillis();
                synchronized (CachingResourceProxy.this) {
                    articleCache.put(id, article);
                    articleTimes.put(id, t);
                }
                cb.onSuccess(article);
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    private static String cacheKey(String country, String category) {
        return country + "|" + category;
    }

    private static List<ResourceArticle> filter(List<ResourceArticle> source,
                                                String category, String query) {
        List<ResourceArticle> out = new ArrayList<>();
        for (ResourceArticle a : source) {
            if (ResourceController.matchesCategory(a, category)
                    && ResourceController.matchesQuery(a, query)) {
                out.add(a);
            }
        }
        return out;
    }
}
