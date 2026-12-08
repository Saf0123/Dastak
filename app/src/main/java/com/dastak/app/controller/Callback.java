package com.dastak.app.controller;

/** Result listener used by every controller (Firebase calls are asynchronous). */
public interface Callback<T> {
    void onSuccess(T result);
    void onError(String message);
}
