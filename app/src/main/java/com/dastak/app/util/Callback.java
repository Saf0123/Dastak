package com.dastak.app.util;

/** Result callback used by every controller method. */
public interface Callback<T> {
    void onSuccess(T result);

    void onError(String message);
}
