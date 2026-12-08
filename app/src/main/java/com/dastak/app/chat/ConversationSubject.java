package com.dastak.app.chat;

import com.dastak.app.model.Message;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * SUBJECT (Observer pattern) - shares a single Firestore message listener across all
 * MessageObservers watching the same conversation, caches the latest list for late joiners,
 * and removes the Firestore listener when the last observer detaches.
 */
public class ConversationSubject {
    public interface Subscription {
        void remove();
    }

    public interface MessageSource {
        Subscription listen(String type, String id, ChatController.MessagesListener listener);
    }

    private final String type;
    private final String id;
    private final MessageSource source;
    private final Runnable onEmpty;
    private final CopyOnWriteArrayList<MessageObserver> observers = new CopyOnWriteArrayList<>();

    private Subscription subscription;
    private List<Message> latestMessages;

    public ConversationSubject(String type, String id) {
        this(type, id, defaultSource(), null);
    }

    public ConversationSubject(String type, String id, MessageSource source) {
        this(type, id, source, null);
    }

    ConversationSubject(String type, String id, MessageSource source, Runnable onEmpty) {
        this.type = type;
        this.id = id;
        this.source = source;
        this.onEmpty = onEmpty;
    }

    private static MessageSource defaultSource() {
        final ChatController controller = ChatController.getInstance();
        return (t, i, listener) -> {
            final ListenerRegistration reg = controller.getMessages(t, i, listener);
            return reg::remove;
        };
    }

    public void attach(MessageObserver observer) {
        if (observer == null) return;
        List<Message> snapshot = null;
        boolean startListener = false;

        synchronized (this) {
            if (!observers.contains(observer)) {
                observers.add(observer);
            }
            if (latestMessages != null) {
                snapshot = new ArrayList<>(latestMessages);
            }
            if (subscription == null) {
                startListener = true;
            }
        }

        if (snapshot != null) {
            observer.onMessagesChanged(snapshot);
        }

        if (startListener) {
            Subscription created = source.listen(type, id, new ChatController.MessagesListener() {
                @Override
                public void onMessages(List<Message> messages) {
                    notifyMessages(messages);
                }

                @Override
                public void onError(String message) {
                    notifyError(message);
                }
            });
            synchronized (this) {
                if (observers.isEmpty()) {
                    if (created != null) created.remove();
                } else {
                    subscription = created;
                }
            }
        }
    }

    public void detach(MessageObserver observer) {
        if (observer == null) return;
        Subscription toRemove = null;
        boolean nowEmpty = false;

        synchronized (this) {
            observers.remove(observer);
            if (observers.isEmpty()) {
                nowEmpty = true;
                toRemove = subscription;
                subscription = null;
                latestMessages = null;
            }
        }

        if (toRemove != null) {
            toRemove.remove();
        }
        if (nowEmpty && onEmpty != null) {
            onEmpty.run();
        }
    }

    public int observerCount() {
        return observers.size();
    }

    public synchronized boolean hasActiveListener() {
        return subscription != null;
    }

    private void notifyMessages(List<Message> messages) {
        List<Message> copy = messages == null ? new ArrayList<>() : new ArrayList<>(messages);
        synchronized (this) {
            latestMessages = copy;
        }
        List<MessageObserver> snapshot = new ArrayList<>(observers);
        for (MessageObserver o : snapshot) {
            o.onMessagesChanged(new ArrayList<>(copy));
        }
    }

    private void notifyError(String message) {
        List<MessageObserver> snapshot = new ArrayList<>(observers);
        for (MessageObserver o : snapshot) {
            o.onError(message);
        }
    }
}
