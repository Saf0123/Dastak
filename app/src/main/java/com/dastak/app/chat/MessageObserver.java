package com.dastak.app.chat;

import com.dastak.app.model.Message;

import java.util.List;

/** OBSERVER - receives real-time message updates or errors for an observed conversation. */
public interface MessageObserver {
    void onMessagesChanged(List<Message> messages);

    void onError(String message);
}
