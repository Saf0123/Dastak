package com.dastak.app.chat;

import android.util.Log;

import com.dastak.app.model.Conversation;
import com.dastak.app.model.Message;
import com.dastak.app.util.Callback;
import com.dastak.app.util.CurrentUser;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Control class for chat (Member B).
 *
 * Group chat   : groups/{groupId}/messages/{messageId}
 * Direct chat  : chats/{uidA_uidB}/messages/{messageId}   (uids sorted, so both sides share one chat)
 * Parent docs  : lastMessage, lastSenderId, lastSenderName, lastMessageTime
 * Read marker  : users/{uid}/reads/{type_id}  { time }
 */
public class ChatController {
    private static ChatController instance;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private ChatController() { }

    public static synchronized ChatController getInstance() {
        if (instance == null) instance = new ChatController();
        return instance;
    }

    public interface MessagesListener {
        void onMessages(List<Message> messages);

        void onError(String message);
    }

    /** Same id for A messaging B and B messaging A. */
    public static String directChatId(String a, String b) {
        return a.compareTo(b) < 0 ? a + "_" + b : b + "_" + a;
    }

    private DocumentReference convRef(String type, String id) {
        String collection = Conversation.TYPE_GROUP.equals(type) ? "groups" : "chats";
        return db.collection(collection).document(id);
    }

    // ---------- conversation list ----------

    public void getConversations(final Callback<List<Conversation>> cb) {
        final String uid = CurrentUser.uid();
        if (uid == null) {
            cb.onError("You are not signed in.");
            return;
        }
        db.collection("users").document(uid).collection("reads").get()
                .addOnSuccessListener(readsSnap -> {
                    final Map<String, Long> reads = new HashMap<>();
                    for (DocumentSnapshot d : readsSnap.getDocuments()) {
                        Timestamp t = d.getTimestamp("time");
                        if (t != null) reads.put(d.getId(), t.toDate().getTime());
                    }
                    db.collection("groups").whereArrayContains("memberIds", uid).get()
                            .addOnSuccessListener(groupSnap ->
                                    db.collection("chats").whereArrayContains("participants", uid).get()
                                            .addOnSuccessListener(chatSnap -> {
                                                List<Conversation> out = new ArrayList<>();
                                                for (DocumentSnapshot d : groupSnap.getDocuments()) {
                                                    out.add(buildGroupConversation(d, uid, reads));
                                                }
                                                for (DocumentSnapshot d : chatSnap.getDocuments()) {
                                                    out.add(buildDirectConversation(d, uid, reads));
                                                }
                                                Collections.sort(out, (a, b) -> Long.compare(b.lastTime, a.lastTime));
                                                cb.onSuccess(out);
                                            })
                                            .addOnFailureListener(e -> cb.onError(e.getMessage())))
                            .addOnFailureListener(e -> cb.onError(e.getMessage()));
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    private Conversation buildGroupConversation(DocumentSnapshot d, String uid, Map<String, Long> reads) {
        Conversation c = new Conversation();
        c.type = Conversation.TYPE_GROUP;
        c.id = d.getId();
        c.title = d.getString("name");
        c.lastTime = millis(d, "lastMessageTime");
        c.lastMessage = preview(d, uid, true);
        c.unread = isUnread(d, uid, reads.get("group_" + c.id), c.lastTime);
        return c;
    }

    @SuppressWarnings("unchecked")
    private Conversation buildDirectConversation(DocumentSnapshot d, String uid, Map<String, Long> reads) {
        Conversation c = new Conversation();
        c.type = Conversation.TYPE_DIRECT;
        c.id = d.getId();
        List<String> participants = (List<String>) d.get("participants");
        if (participants != null) {
            for (String p : participants) {
                if (!p.equals(uid)) c.otherUserId = p;
            }
        }
        Map<String, Object> names = (Map<String, Object>) d.get("names");
        Object name = (names != null && c.otherUserId != null) ? names.get(c.otherUserId) : null;
        c.title = name == null ? "Student" : String.valueOf(name);
        c.lastTime = millis(d, "lastMessageTime");
        c.lastMessage = preview(d, uid, false);
        c.unread = isUnread(d, uid, reads.get("direct_" + c.id), c.lastTime);
        return c;
    }

    private static long millis(DocumentSnapshot d, String field) {
        Timestamp t = d.getTimestamp(field);
        return t == null ? 0 : t.toDate().getTime();
    }

    private static String preview(DocumentSnapshot d, String uid, boolean group) {
        String text = d.getString("lastMessage");
        if (text == null) return "No messages yet";
        if (Boolean.TRUE.equals(d.getBoolean("lastMessageHidden"))
                || "[Message removed]".equals(text)) {
            return "Message removed";
        }
        if (uid.equals(d.getString("lastSenderId"))) return "You: " + text;
        if (group) {
            String n = d.getString("lastSenderName");
            return (n == null ? "" : n + ": ") + text;
        }
        return text;
    }

    private static boolean isUnread(DocumentSnapshot d, String uid, Long readTime, long lastTime) {
        if (lastTime <= 0 || uid.equals(d.getString("lastSenderId"))) return false;
        return readTime == null || lastTime > readTime;
    }

    // ---------- opening chats ----------

    /** Opens (or creates) the one-to-one chat with another student. Returns the chat id. */
    public void startDirectConversation(final String otherUid, final String otherName,
                                        final Callback<String> cb) {
        CurrentUser.load(new Callback<CurrentUser>() {
            @Override
            public void onSuccess(CurrentUser me) {
                if (!me.state.canSendMessage()) {
                    cb.onError(me.state.message());
                    return;
                }
                final String chatId = directChatId(me.uid, otherUid);
                Map<String, Object> names = new HashMap<>();
                names.put(me.uid, me.fullName == null ? "Student" : me.fullName);
                names.put(otherUid, otherName == null ? "Student" : otherName);
                Map<String, Object> data = new HashMap<>();
                data.put("type", Conversation.TYPE_DIRECT);
                data.put("participants", Arrays.asList(me.uid, otherUid));
                data.put("names", names);
                db.collection("chats").document(chatId).set(data, SetOptions.merge())
                        .addOnSuccessListener(v -> cb.onSuccess(chatId))
                        .addOnFailureListener(e -> cb.onError(e.getMessage()));
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    /** The group chat shares the group's id. */
    public void getGroupConversation(String groupId, final Callback<Conversation> cb) {
        db.collection("groups").document(groupId).get()
                .addOnSuccessListener(d -> {
                    if (!d.exists()) {
                        cb.onError("This group no longer exists.");
                        return;
                    }
                    Conversation c = new Conversation();
                    c.type = Conversation.TYPE_GROUP;
                    c.id = d.getId();
                    c.title = d.getString("name");
                    cb.onSuccess(c);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    // ---------- messages ----------

    /** Live listener. The caller must call remove() on the result in onStop. */
    public ListenerRegistration getMessages(String type, String id, final MessagesListener listener) {
        return convRef(type, id).collection("messages")
                .orderBy("timestamp")
                .limitToLast(50)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        listener.onError(e.getMessage());
                        return;
                    }
                    if (snap == null) return;
                    List<Message> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Message m = Message.fromDoc(d);
                        if (!m.hidden) list.add(m); // hidden by auto-hide moderation
                    }
                    listener.onMessages(list);
                });
    }

    public void sendMessage(final String type, final String id, final String text,
                            final Callback<Void> cb) {
        final String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            cb.onError("Type a message first.");
            return;
        }
        CurrentUser.load(new Callback<CurrentUser>() {
            @Override
            public void onSuccess(CurrentUser me) {
                if (!me.state.canSendMessage()) {
                    cb.onError(me.state.message());
                    return;
                }
                final DocumentReference conv = convRef(type, id);
                Map<String, Object> msg = new HashMap<>();
                msg.put("senderId", me.uid);
                msg.put("senderName", me.fullName);
                msg.put("text", trimmed);
                msg.put("timestamp", FieldValue.serverTimestamp());
                msg.put("hidden", false);

                Map<String, Object> parent = new HashMap<>();
                parent.put("lastMessage", trimmed);
                parent.put("lastSenderId", me.uid);
                parent.put("lastSenderName", me.fullName);
                parent.put("lastMessageTime", FieldValue.serverTimestamp());

                conv.collection("messages").add(msg)
                        .addOnSuccessListener(r -> {
                            conv.update(parent).addOnFailureListener(err ->
                                    Log.w("Dastak", "Failed to update conversation preview for " + type + "/" + id, err));
                            cb.onSuccess(null);
                        })
                        .addOnFailureListener(e -> cb.onError(e.getMessage()));
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    /** Remembers when this student last opened a chat, for the unread badge. */
    public void markRead(String type, String id) {
        String uid = CurrentUser.uid();
        if (uid == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("time", FieldValue.serverTimestamp());
        db.collection("users").document(uid).collection("reads")
                .document(type + "_" + id).set(data)
                .addOnFailureListener(err ->
                        Log.w("Dastak", "Failed to mark conversation read: " + type + "_" + id, err));
    }

    /**
     * TEMPORARY. The class diagram says ChatScreen.reportMessage calls
     * ModerationController.submitReport (Member A). Replace the body of this method with that
     * call when A pushes it. targetId is the full Firestore path of the message.
     */
    public void submitMessageReport(String type, String id, String messageId, String reason,
                                    final Callback<Void> cb) {
        String uid = CurrentUser.uid();
        if (uid == null) {
            cb.onError("You are not signed in.");
            return;
        }
        String collection = Conversation.TYPE_GROUP.equals(type) ? "groups" : "chats";
        Map<String, Object> report = new HashMap<>();
        report.put("targetType", "MESSAGE");
        report.put("targetId", collection + "/" + id + "/messages/" + messageId);
        report.put("reporterId", uid);
        report.put("reason", reason);
        report.put("status", "OPEN");
        report.put("createdAt", FieldValue.serverTimestamp());
        db.collection("reports").add(report)
                .addOnSuccessListener(r -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }
}
