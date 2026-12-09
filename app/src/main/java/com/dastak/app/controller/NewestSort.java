package com.dastak.app.controller;

import com.dastak.app.model.Answer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** CONCRETE STRATEGY - sorts answers from newest to oldest. */
public class NewestSort implements AnswerSort {
    @Override
    public List<Answer> sort(List<Answer> answers) {
        List<Answer> copy = new ArrayList<>(answers);
        Collections.sort(copy, (a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
        return copy;
    }
}
