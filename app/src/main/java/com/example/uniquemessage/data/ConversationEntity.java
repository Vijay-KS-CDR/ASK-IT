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

    public String primaryCategory = "General";
    public boolean isImportant = true;
    public int confidenceScore = 0;
    public String matchedSender = "";
    public String matchedKeywords = "";
    public String regexMatches = "";
    public String explanation = "";

    public ConversationEntity() {}

    @androidx.room.Ignore
    public ConversationEntity(@NonNull String address, long threadId, String displayName, String classification, boolean userOverride, long lastUpdated, long movedToBinTime) {
        this(address, threadId, displayName, classification, userOverride, lastUpdated, movedToBinTime, "General", true, 0, "", "", "", "");
    }

    @androidx.room.Ignore
    public ConversationEntity(@NonNull String address, long threadId, String displayName, String classification, boolean userOverride, long lastUpdated, long movedToBinTime, String primaryCategory, int confidenceScore, String explanation) {
        this(address, threadId, displayName, classification, userOverride, lastUpdated, movedToBinTime, primaryCategory, Message.CLASSIFICATION_IMPORTANT.equals(classification), confidenceScore, "", "", "", explanation);
    }

    @androidx.room.Ignore
    public ConversationEntity(@NonNull String address, long threadId, String displayName, String classification, boolean userOverride, long lastUpdated, long movedToBinTime,
                              String primaryCategory, boolean isImportant, int confidenceScore, String matchedSender, String matchedKeywords, String regexMatches, String explanation) {
        this.address = address;
        this.threadId = threadId;
        this.displayName = displayName;
        this.classification = classification;
        this.userOverride = userOverride;
        this.lastUpdated = lastUpdated;
        this.movedToBinTime = movedToBinTime;
        this.primaryCategory = primaryCategory != null ? primaryCategory : "General";
        this.isImportant = isImportant;
        this.confidenceScore = confidenceScore;
        this.matchedSender = matchedSender != null ? matchedSender : "";
        this.matchedKeywords = matchedKeywords != null ? matchedKeywords : "";
        this.regexMatches = regexMatches != null ? regexMatches : "";
        this.explanation = explanation != null ? explanation : "";
    }
}
