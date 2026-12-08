package com.dastak.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.dastak.app.chat.ChatController;
import com.dastak.app.chat.ConversationSubject;
import com.dastak.app.chat.MessageObserver;
import com.dastak.app.model.Message;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ConversationSubjectTest {

    private static final class FakeSource implements ConversationSubject.MessageSource {
        int listenCalls = 0;
        int removeCalls = 0;
        ChatController.MessagesListener activeListener;

        @Override
        public ConversationSubject.Subscription listen(String type, String id,
                                                         ChatController.MessagesListener listener) {
            listenCalls++;
            activeListener = listener;
            return () -> {
                removeCalls++;
                activeListener = null;
            };
        }

        void emitMessages(List<Message> messages) {
            if (activeListener != null) activeListener.onMessages(messages);
        }

        void emitError(String err) {
            if (activeListener != null) activeListener.onError(err);
        }
    }

    private static final class RecordingObserver implements MessageObserver {
        final List<List<Message>> received = new ArrayList<>();
        final List<String> errors = new ArrayList<>();

        @Override
        public void onMessagesChanged(List<Message> messages) {
            received.add(messages);
        }

        @Override
        public void onError(String message) {
            errors.add(message);
        }
    }

    private static Message msg(String id, String text) {
        Message m = new Message();
        m.id = id;
        m.text = text;
        return m;
    }

    @Test
    public void singleListenerSharedAndRemovedOnLastDetach() {
        FakeSource fake = new FakeSource();
        ConversationSubject subject = new ConversationSubject("group", "g1", fake);

        RecordingObserver first = new RecordingObserver();
        RecordingObserver second = new RecordingObserver();

        subject.attach(first);
        assertEquals(1, fake.listenCalls);
        assertTrue(subject.hasActiveListener());

        List<Message> batch1 = Collections.singletonList(msg("m1", "Salam"));
        fake.emitMessages(batch1);
        assertEquals(1, first.received.size());
        assertEquals("Salam", first.received.get(0).get(0).text);

        // Late joiner gets the cached list immediately without opening a second listener.
        subject.attach(second);
        assertEquals(1, fake.listenCalls);
        assertEquals(1, second.received.size());
        assertEquals("Salam", second.received.get(0).get(0).text);

        // Detaching first observer keeps listener active for the second observer.
        subject.detach(first);
        assertEquals(0, fake.removeCalls);
        assertTrue(subject.hasActiveListener());

        // Detaching last observer removes the listener.
        subject.detach(second);
        assertEquals(1, fake.removeCalls);
        assertFalse(subject.hasActiveListener());
        assertEquals(0, subject.observerCount());
    }

    @Test
    public void errorsForwardedToAllObservers() {
        FakeSource fake = new FakeSource();
        ConversationSubject subject = new ConversationSubject("direct", "u1_u2", fake);

        RecordingObserver obs = new RecordingObserver();
        subject.attach(obs);
        fake.emitError("Network error");

        assertEquals(1, obs.errors.size());
        assertEquals("Network error", obs.errors.get(0));
    }
}
