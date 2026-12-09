package com.dastak.app.controller;

import com.dastak.app.model.Answer;

import java.util.List;

/** STRATEGY - swappable sorting algorithm for Q&A answers. */
public interface AnswerSort {
    List<Answer> sort(List<Answer> answers);
}
