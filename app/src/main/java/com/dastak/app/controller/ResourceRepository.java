package com.dastak.app.controller;

import com.dastak.app.model.ResourceArticle;

import java.util.List;

/** SUBJECT - read interface shared by ResourceController and CachingResourceProxy. */
public interface ResourceRepository {
    void searchArticles(String query, String category, String country, Callback<List<ResourceArticle>> cb);

    void getArticle(String id, Callback<ResourceArticle> cb);
}
