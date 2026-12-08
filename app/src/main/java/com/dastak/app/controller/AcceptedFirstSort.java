package com.dastak.app.controller;

import com.dastak.app.model.Answer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** CONCRETE STRATEGY - puts accepted answers first, then highest upvotes, then newest. */
public class AcceptedFirstSort implements AnswerSort {
    @Override
    public List<Answer> sort(List<Answer> answers) {
        List<Answer> copy = new ArrayList<>(answers);
        Collections.sort(copy, (a, b) -> {
            if (a.isAccepted() != b.isAccepted()) return a.isAccepted() ? -1 : 1;
            int voteCmp = Long.compare(b.getUpvotes(), a.getUpvotes());
            if (voteCmp != 0) return voteCmp;
            return b.getCreatedAt().compareTo(a.getCreatedAt());
        });
        return copy;
    }
}
