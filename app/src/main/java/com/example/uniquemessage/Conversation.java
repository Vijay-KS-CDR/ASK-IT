package com.example.uniquemessage;

public class Conversation {
    public String address;
    public String name;
    public String initials;
    public String lastMessage;
    public String time;
    public long date;
    public int unreadCount;
    public int avatarColor;

    public Conversation() {}

    @androidx.room.Ignore
    public Conversation(String address, String name, String initials, String lastMessage, String time, long date, int unreadCount, int avatarColor) {
        this.address = address;
        this.name = name;
        this.initials = initials;
        this.lastMessage = lastMessage;
        this.time = time;
        this.date = date;
        this.unreadCount = unreadCount;
        this.avatarColor = avatarColor;
    }
}
