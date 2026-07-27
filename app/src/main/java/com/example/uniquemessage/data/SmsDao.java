package com.example.uniquemessage.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.uniquemessage.Conversation;
import com.example.uniquemessage.Message;

import java.util.List;

@Dao
public interface SmsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertMessage(Message message);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertMessages(List<Message> messages);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdateConversation(ConversationEntity conversation);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertOrUpdateConversations(List<ConversationEntity> conversations);

    @Query("SELECT * FROM conversations WHERE address = :address LIMIT 1")
    ConversationEntity getConversationEntityByAddress(String address);

    @Query("SELECT * FROM conversations WHERE userOverride = 0")
    List<ConversationEntity> getNonOverriddenConversationsSync();

    @Query("SELECT m.address AS address, " +
           "COALESCE(NULLIF(c.displayName, ''), m.address) AS name, " +
           "COALESCE(m.senderInitials, '?') AS initials, " +
           "COALESCE(m.text, '') AS lastMessage, " +
           "COALESCE(m.time, '') AS time, " +
           "m.date AS date, " +
           "0 AS unreadCount, " +
           "COALESCE(m.avatarColor, -6546256) AS avatarColor " +
           "FROM messages m " +
           "LEFT JOIN conversations c ON c.address = m.address " +
           "WHERE m.id IN (SELECT MAX(id) FROM messages GROUP BY address) " +
           "ORDER BY m.date DESC")
    LiveData<List<Conversation>> getAllConversations();

    @Query("SELECT " +
           "c.address AS address, " +
           "COALESCE(NULLIF(c.displayName, ''), m.address) AS name, " +
           "COALESCE(m.senderInitials, '?') AS initials, " +
           "COALESCE(m.text, '') AS lastMessage, " +
           "COALESCE(m.time, '') AS time, " +
           "COALESCE(m.date, c.lastUpdated) AS date, " +
           "0 AS unreadCount, " +
           "COALESCE(m.avatarColor, -6546256) AS avatarColor " +
           "FROM conversations c " +
           "LEFT JOIN messages m ON m.id = (SELECT MAX(id) FROM messages WHERE address = c.address) " +
           "WHERE c.classification = :classification " +
           "ORDER BY c.lastUpdated DESC, m.date DESC")
    LiveData<List<Conversation>> getAllConversationsByClassification(String classification);

    @Query("SELECT DISTINCT address FROM messages WHERE address IS NOT NULL AND address != ''")
    List<String> getAllMessageAddressesSync();

    @Query("SELECT * FROM messages WHERE classification = 'BIN' ORDER BY date DESC")
    LiveData<List<Message>> getBinMessages();

    @Query("SELECT * FROM messages WHERE classification = 'BIN'")
    List<Message> getBinMessagesSync();

    @Query("SELECT address FROM conversations WHERE classification = 'BIN'")
    List<String> getBinConversationAddressesSync();

    @Query("SELECT * FROM messages WHERE address = :address ORDER BY date ASC")
    LiveData<List<Message>> getMessagesForAddress(String address);

    @Query("SELECT text FROM messages WHERE address = :address ORDER BY date DESC LIMIT 1")
    String getLastMessageTextForAddressSync(String address);

    @Query("SELECT * FROM messages WHERE address = :address ORDER BY date DESC LIMIT 1")
    Message getLastMessageForAddressSync(String address);

    @Query("SELECT * FROM conversations WHERE primaryCategory = 'OTP' AND userOverride = 0")
    List<ConversationEntity> getNonOverriddenOtpConversationsSync();

    @Query("SELECT MAX(date) FROM messages")
    long getMaxDate();

    @Query("SELECT COUNT(*) FROM messages")
    int getMessageCount();

    @Query("SELECT COUNT(*) FROM conversations")
    int getConversationCount();

    @Query("UPDATE conversations SET classification = :classification, userOverride = :userOverride, movedToBinTime = :movedToBinTime WHERE address = :address")
    void updateConversationClassification(String address, String classification, boolean userOverride, long movedToBinTime);

    @Query("UPDATE messages SET classification = :classification, movedToBinTime = :movedToBinTime WHERE id = :id")
    void updateClassification(long id, String classification, long movedToBinTime);

    @Query("UPDATE messages SET classification = :classification, movedToBinTime = :movedToBinTime WHERE address = :address")
    void updateClassificationForAddress(String address, String classification, long movedToBinTime);

    @Query("DELETE FROM messages WHERE address = :address")
    void deleteMessagesForAddress(String address);

    @Query("DELETE FROM conversations WHERE address = :address")
    void deleteConversationEntity(String address);

    @Query("DELETE FROM messages WHERE address IN (SELECT address FROM conversations WHERE classification = 'BIN')")
    void deleteBinMessages();

    @Query("DELETE FROM conversations WHERE classification = 'BIN'")
    void deleteBinConversations();

    @Query("DELETE FROM messages WHERE address IN (SELECT address FROM conversations WHERE classification = 'BIN' AND movedToBinTime > 0 AND movedToBinTime <= :cutoffTime)")
    int deleteExpiredBinMessages(long cutoffTime);

    @Query("DELETE FROM conversations WHERE classification = 'BIN' AND movedToBinTime > 0 AND movedToBinTime <= :cutoffTime")
    int deleteExpiredBinConversations(long cutoffTime);

    @Query("DELETE FROM messages WHERE id = :id")
    void deleteMessageById(long id);

    @Query("UPDATE messages SET translatedLanguage = :lang, translatedText = :text, translationStatus = :status WHERE id = :id")
    void updateTranslation(long id, String lang, String text, int status);

    @Query("UPDATE messages SET translatedLanguage = :lang, translatedText = :text, translationStatus = :status WHERE smsId = :smsId AND smsId > 0")
    void updateTranslationBySmsId(long smsId, String lang, String text, int status);

    @Query("UPDATE messages SET translatedLanguage = :lang, translatedText = :text, translationStatus = :status WHERE text = :smsText")
    void updateTranslationByText(String smsText, String lang, String text, int status);

    @Query("SELECT translatedText FROM messages WHERE text = :smsText AND translationStatus = 2 LIMIT 1")
    String getCachedTranslation(String smsText);

    @Query("SELECT * FROM messages WHERE (smsId = :smsId AND smsId > 0) OR (address = :address AND text = :text AND ABS(date - :date) < 5000) LIMIT 1")
    Message findExistingMessage(long smsId, String address, String text, long date);
}
