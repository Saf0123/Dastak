package com.dastak.app.controller;

import com.dastak.app.model.Answer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** CONCRETE STRATEGY - sorts answers by highest upvote count, then newest. */
public class MostUpvotedSort implements AnswerSort {
    @Override
    public List<Answer> sort(List<Answer> answers) {
        List<Answer> copy = new ArrayList<>(answers);
        Collections.sort(copy, (a, b) -> {
            int voteCmp = Long.compare(b.getUpvotes(), a.getUpvotes());
            if (voteCmp != 0) return voteCmp;
            return b.getCreatedAt().compareTo(a.getCreatedAt());
        });
        return copy;
    }
}
