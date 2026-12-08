package com.dastak.app.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

public class Message {
    public String id;
    public String senderId;
    public String senderName;
    public String text;
    public long timestamp;
    public boolean hidden;

    public static Message fromDoc(DocumentSnapshot d) {
        Message m = new Message();
        m.id = d.getId();
        m.senderId = d.getString("senderId");
        m.senderName = d.getString("senderName");
        m.text = d.getString("text");
        Timestamp t = d.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        m.timestamp = t == null ? 0 : t.toDate().getTime();
        Boolean h = d.getBoolean("hidden");
        m.hidden = h != null && h;
        return m;
    }

    public boolean isMine(String uid) {
        return uid != null && uid.equals(senderId);
    }
}
