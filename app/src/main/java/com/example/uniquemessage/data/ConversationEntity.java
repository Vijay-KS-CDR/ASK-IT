package com.example.uniquemessage.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.example.uniquemessage.Message;

@Entity(tableName = "conversations")
public class ConversationEntity {

    @PrimaryKey
    @NonNull
    public String address = "";

    public long threadId;
    public String displayName;
    public String classification = Message.CLASSIFICATION_IMPORTANT;
    public boolean userOverride = false;
    public long lastUpdated = 0L;
    public long movedToBinTime = 0L;

    public ConversationEntity() {}

    @androidx.room.Ignore
    public ConversationEntity(@NonNull String address, long threadId, String displayName, String classification, boolean userOverride, long lastUpdated, long movedToBinTime) {
        this.address = address;
        this.threadId = threadId;
        this.displayName = displayName;
        this.classification = classification;
        this.userOverride = userOverride;
        this.lastUpdated = lastUpdated;
        this.movedToBinTime = movedToBinTime;
    }
}
