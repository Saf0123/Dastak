package com.dastak.app.model;

public class Conversation {
    public static final String TYPE_GROUP = "group";
    public static final String TYPE_DIRECT = "direct";

    public String id;
    public String type;
    public String title;
    public String lastMessage;
    public String otherUserId;
    public long lastTime;
    public boolean unread;

    public boolean isGroup() {
        return TYPE_GROUP.equals(type);
    }
}
