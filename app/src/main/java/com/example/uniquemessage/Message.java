package com.example.uniquemessage;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "messages")
public class    Message {
    public static final int TYPE_INCOMING = 0;
    public static final int TYPE_OUTGOING = 1;

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long smsId;
    public String address;
    public long date;

    public int type;
    public String text;
    public String time;
    public String senderInitials;
    public int avatarColor;

    public static final int STATUS_NONE = 0;
    public static final int STATUS_LOADING = 1;
    public static final int STATUS_SUCCESS = 2;
    public static final int STATUS_ERROR = 3;

    // translated content, populated after translation
    public String translatedLanguage;
    public String translatedText;
    public int translationStatus = STATUS_NONE;

    // attachment data
    public String attachmentUri;
    public String attachmentType;

    // Classification constants
    public static final String CLASSIFICATION_IMPORTANT = "IMPORTANT";
    public static final String CLASSIFICATION_BIN = "BIN";

    public String classification = CLASSIFICATION_IMPORTANT;
    public long movedToBinTime = 0L;
    public boolean isOtp = false;

    public Message() {}

    @androidx.room.Ignore
    public Message(int type, String text, String time, String senderInitials, int avatarColor) {
        this.type = type;
        this.text = text;
        this.time = time;
        this.senderInitials = senderInitials;
        this.avatarColor = avatarColor;
        this.classification = CLASSIFICATION_IMPORTANT;
        this.movedToBinTime = 0L;
        this.isOtp = false;
    }
}
