package com.dastak.app.chat;

import java.util.HashMap;
import java.util.Map;

/**
 * SINGLETON REGISTRY - returns the same ConversationSubject instance for a given (type, id)
 * so ChatFragment and ChatListFragment share one Firestore listener, and drops it once empty.
 */
public class ConversationRegistry {
    private static ConversationRegistry instance;

    private final Map<String, ConversationSubject> subjects = new HashMap<>();

    private ConversationRegistry() { }

    public static synchronized ConversationRegistry getInstance() {
        if (instance == null) instance = new ConversationRegistry();
        return instance;
    }

    public synchronized ConversationSubject get(String type, String id) {
        final String key = type + "_" + id;
        ConversationSubject existing = subjects.get(key);
        if (existing != null) return existing;

        final ConversationSubject[] holder = new ConversationSubject[1];
        ConversationSubject created = new ConversationSubject(
                type,
                id,
                defaultSource(),
                () -> dropIfEmpty(key, holder[0])
        );
        holder[0] = created;
        subjects.put(key, created);
        return created;
    }

    private static ConversationSubject.MessageSource defaultSource() {
        final ChatController controller = ChatController.getInstance();
        return (t, i, listener) -> controller.getMessages(t, i, listener)::remove;
    }

    private synchronized void dropIfEmpty(String key, ConversationSubject subject) {
        if (subjects.get(key) == subject && subject.observerCount() == 0) {
            subjects.remove(key);
        }
    }

    public synchronized int activeCount() {
        return subjects.size();
    }
}
