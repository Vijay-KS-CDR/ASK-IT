package com.example.uniquemessage.data;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.Telephony;

import android.Manifest;
import android.content.pm.PackageManager;
import android.util.Log;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;

import com.example.uniquemessage.Conversation;
import com.example.uniquemessage.Message;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class SmsRepository {
    private final SmsDao smsDao;
    private final Context context;
    private static ContentObserver smsObserver = null;
    private static boolean isObserverRegistered = false;

    public SmsRepository(Context context) {
        this.context = context.getApplicationContext();
        AppDatabase db = AppDatabase.getDatabase(this.context);
        smsDao = db.smsDao();

        if (!isObserverRegistered) {
            smsObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    super.onChange(selfChange);
                    syncSmsDatabase();
                }
            };
            this.context.getContentResolver().registerContentObserver(Telephony.Sms.CONTENT_URI, true, smsObserver);
            isObserverRegistered = true;
        }

        scheduleBinCleanupWork();
        processExpiredOtpConversations();
    }

    public LiveData<List<Conversation>> getAllConversations() {
        return smsDao.getAllConversations();
    }

    public LiveData<List<Conversation>> getAllConversationsByClassification(String classification) {
        return smsDao.getAllConversationsByClassification(classification);
    }

    public LiveData<List<Message>> getBinMessages() {
        return smsDao.getBinMessages();
    }

    public LiveData<List<Message>> getMessagesForAddress(String address) {
        return smsDao.getMessagesForAddress(address);
    }

    public void syncSmsDatabase() {
        new Thread(() -> {
            boolean hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED;
            Log.d("SmsRepository", "[SMS_SYNC] READ_SMS permission granted: " + hasPermission);
            if (!hasPermission) {
                Log.w("SmsRepository", "[SMS_SYNC] Cannot query system SMS: READ_SMS permission not granted");
                return;
            }

            Log.d("SmsRepository", "[SMS_SYNC] SMS Provider query started: Uri = content://sms/");
            ContentResolver cr = context.getContentResolver();
            Cursor cursor = null;
            try {
                cursor = cr.query(Telephony.Sms.CONTENT_URI, null, null, null, Telephony.Sms.DEFAULT_SORT_ORDER);
            } catch (Exception e) {
                Log.e("SmsRepository", "[SMS_SYNC] Error querying Telephony.Sms.CONTENT_URI", e);
            }

            int cursorCount = (cursor != null) ? cursor.getCount() : 0;
            Log.d("SmsRepository", "[SMS_SYNC] SMS count returned / Cursor count = " + cursorCount);

            int existingMsgCount = smsDao.getMessageCount();
            if (existingMsgCount == 0 && cursorCount > 0) {
                Log.d("SmsRepository", "[SMS_SYNC] Room database is EMPTY (" + existingMsgCount + " messages). Automatically rebuilding local database from system SMS Provider...");
            }

            int importedCount = 0;
            if (cursor != null && cursor.moveToFirst()) {
                Log.d("SmsRepository", "[SMS_SYNC] Initial SMS synchronization into Room executing...");
                List<Message> messagesToInsert = new ArrayList<>();
                SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
                int idIndex = cursor.getColumnIndex(Telephony.Sms._ID);
                if (idIndex == -1) idIndex = cursor.getColumnIndex("_id");

                int addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS);
                if (addressIndex == -1) addressIndex = cursor.getColumnIndex("address");

                int dateIndex = cursor.getColumnIndex(Telephony.Sms.DATE);
                if (dateIndex == -1) dateIndex = cursor.getColumnIndex("date");

                int bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY);
                if (bodyIndex == -1) bodyIndex = cursor.getColumnIndex("body");

                int typeIndex = cursor.getColumnIndex(Telephony.Sms.TYPE);
                if (typeIndex == -1) typeIndex = cursor.getColumnIndex("type");

                int threadIdIndex = cursor.getColumnIndex(Telephony.Sms.THREAD_ID);
                if (threadIdIndex == -1) threadIdIndex = cursor.getColumnIndex("thread_id");

                do {
                    long smsId = idIndex != -1 ? cursor.getLong(idIndex) : 0;
                    String address = addressIndex != -1 ? cursor.getString(addressIndex) : "";
                    if (address == null || address.trim().isEmpty()) {
                        address = "Unknown";
                    }
                    address = address.trim();
                    long date = dateIndex != -1 ? cursor.getLong(dateIndex) : 0;
                    String body = bodyIndex != -1 ? cursor.getString(bodyIndex) : "";
                    if (body == null) body = "";
                    int type = typeIndex != -1 ? cursor.getInt(typeIndex) : Telephony.Sms.MESSAGE_TYPE_INBOX;
                    long threadId = threadIdIndex != -1 ? cursor.getLong(threadIdIndex) : 0;

                    int mappedType = (type == Telephony.Sms.MESSAGE_TYPE_SENT) ? Message.TYPE_OUTGOING : Message.TYPE_INCOMING;
                    String timeStr = timeFormat.format(new Date(date));

                    Message existing = smsDao.findExistingMessage(smsId, address, body, date);
                    if (existing == null) {
                        Message msg = new Message(mappedType, body, timeStr, getInitials(address), getAvatarColor(address));
                        msg.smsId = smsId;
                        msg.address = address;
                        msg.date = date;
                        
                        ConversationEntity conv = smsDao.getConversationEntityByAddress(address);
                        String classification;
                        if (conv != null) {
                            String contactName = getContactName(address);
                            boolean isContact = contactName != null && !contactName.isEmpty() && !contactName.equals(address);
                            com.example.uniquemessage.data.classification.ClassificationResult localCheck = ConversationClassifier.classifyThreadLocalOnly(address, body, isContact);
                            String newClass = localCheck.getLegacyClassification();

                            // Migrate stale database record if classifier output differs from stored classification (unless userOverride == true)
                            if (!conv.userOverride && !newClass.equals(conv.classification)) {
                                String oldClass = conv.classification;
                                conv.classification = newClass;
                                conv.isImportant = localCheck.isImportant();
                                conv.primaryCategory = localCheck.getCategoryDisplayName();
                                conv.confidenceScore = localCheck.getConfidenceScore();
                                conv.matchedSender = localCheck.getMatchedSender();
                                conv.matchedKeywords = String.join(", ", localCheck.getMatchedKeywords());
                                conv.regexMatches = String.join(", ", localCheck.getRegexMatches());
                                conv.explanation = localCheck.getExplanation();
                                conv.movedToBinTime = Message.CLASSIFICATION_BIN.equals(newClass) ? System.currentTimeMillis() : 0L;
                                conv.lastUpdated = Math.max(conv.lastUpdated, date);
                                smsDao.insertOrUpdateConversation(conv);
                                smsDao.updateClassificationForAddress(address, newClass, conv.movedToBinTime);

                                Log.d("SmsRepository", "[STALE_CONVERSATION_MIGRATION]\n" +
                                        "Original Sender: " + address + "\n" +
                                        "Normalized Provider: " + localCheck.getMatchedSender() + "\n" +
                                        "Old Classification: " + oldClass + "\n" +
                                        "New Classification: " + newClass);
                                classification = newClass;
                            } else {
                                classification = conv.classification;
                                conv.lastUpdated = Math.max(conv.lastUpdated, date);
                                smsDao.insertOrUpdateConversation(conv);

                                Log.d("SmsRepository", "[CONVERSATION_PERSISTENCE]\n" +
                                        "Address: " + address + "\n" +
                                        "Provider: " + (conv.matchedSender != null && !conv.matchedSender.isEmpty() ? conv.matchedSender : address) + "\n" +
                                        "Previous Classification: " + conv.classification + "\n" +
                                        "New Classification: " + conv.classification + "\n" +
                                        "Reason: Preserved existing conversation classification during SMS sync\n" +
                                        "Was Reclassified: NO");
                            }
                        } else {
                            // First time seeing this conversation address!
                            String contactName = getContactName(address);
                            boolean isContact = contactName != null && !contactName.isEmpty() && !contactName.equals(address);
                            com.example.uniquemessage.data.classification.ClassificationResult result = ConversationClassifier.classifyThreadLocalOnly(address, body, isContact);
                            classification = result.getLegacyClassification();

                            long movedTime = Message.CLASSIFICATION_BIN.equals(classification) ? System.currentTimeMillis() : 0L;
                            ConversationEntity newConv = new ConversationEntity(
                                    address,
                                    threadId,
                                    contactName != null ? contactName : address,
                                    classification,
                                    false,
                                    date,
                                    movedTime,
                                    result.getCategoryDisplayName(),
                                    result.isImportant(),
                                    result.getConfidenceScore(),
                                    result.getMatchedSender(),
                                    String.join(", ", result.getMatchedKeywords()),
                                    String.join(", ", result.getRegexMatches()),
                                    result.getExplanation()
                            );
                            smsDao.insertOrUpdateConversation(newConv);

                            Log.d("SmsRepository", "[TELECOM_RULE]\n" +
                                    "Original Sender: " + address + "\n" +
                                    "Normalized Provider: " + result.getMatchedSender() + "\n" +
                                    "Rule Applied: Telecom Provider Always BIN Rule\n" +
                                    "Old Classification: None\n" +
                                    "New Classification: " + classification);
                        }

                        msg.classification = classification;
                        messagesToInsert.add(msg);
                        importedCount++;
                    }
                } while (cursor.moveToNext());

                cursor.close();
                if (!messagesToInsert.isEmpty()) {
                    smsDao.insertMessages(messagesToInsert);
                }
            }

            Log.d("SmsRepository", "[SMS_SYNC] Import completed. Number of SMS imported = " + importedCount);

            processExpiredOtpConversations();

            int convCount = smsDao.getConversationCount();
            Log.d("SmsRepository", "[SMS_SYNC] Conversation count = " + convCount);
        }).start();
    }

    public static long OTP_EXPIRATION_MS = 3600000L; // 1 hour default

    public void processExpiredOtpConversations() {
        new Thread(() -> {
            try {
                long now = System.currentTimeMillis();
                long expirationMs = new BinSettingsManager(context).getOtpAutoMoveMs();
                List<ConversationEntity> otpConvs = smsDao.getNonOverriddenOtpConversationsSync();
                if (otpConvs != null) {
                    for (ConversationEntity conv : otpConvs) {
                        if (conv != null && !conv.userOverride && conv.address != null && !conv.address.isEmpty()) {
                            String cleanAddr = conv.address.trim();
                            Message lastMsg = smsDao.getLastMessageForAddressSync(cleanAddr);
                            long latestDate = (lastMsg != null) ? lastMsg.date : conv.lastUpdated;

                            if (latestDate > 0) {
                                long ageMs = now - latestDate;
                                boolean isOtpCategory = "OTP".equalsIgnoreCase(conv.primaryCategory);

                                if (isOtpCategory) {
                                    if (ageMs >= expirationMs) {
                                        // Expired (> configured duration old) -> Move to BIN
                                        if (!Message.CLASSIFICATION_BIN.equals(conv.classification) || conv.isImportant) {
                                            Log.d("SmsRepository", "[OTP_LIFECYCLE] Moving expired OTP conversation for address " + cleanAddr + " to BIN (age: " + (ageMs / 60000) + " mins)");
                                            conv.classification = Message.CLASSIFICATION_BIN;
                                            conv.isImportant = false;
                                            conv.movedToBinTime = now;
                                            smsDao.insertOrUpdateConversation(conv);
                                            smsDao.updateClassificationForAddress(cleanAddr, Message.CLASSIFICATION_BIN, now);
                                        }
                                    } else {
                                        // Fresh (< configured duration old) -> Keep in IMPORTANT
                                        if (!Message.CLASSIFICATION_IMPORTANT.equals(conv.classification) || !conv.isImportant) {
                                            Log.d("SmsRepository", "[OTP_LIFECYCLE] Keeping active OTP conversation for address " + cleanAddr + " in IMPORTANT (age: " + (ageMs / 60000) + " mins)");
                                            conv.classification = Message.CLASSIFICATION_IMPORTANT;
                                            conv.isImportant = true;
                                            conv.movedToBinTime = 0L;
                                            smsDao.insertOrUpdateConversation(conv);
                                            smsDao.updateClassificationForAddress(cleanAddr, Message.CLASSIFICATION_IMPORTANT, 0L);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Log.e("SmsRepository", "[OTP_LIFECYCLE] Error processing expired OTP conversations", e);
            }
        }).start();
    }

    public void reclassifyAllConversations() {
        try {
            List<String> addresses = smsDao.getAllMessageAddressesSync();
            if (addresses != null) {
                for (String addr : addresses) {
                    if (addr != null && !addr.trim().isEmpty()) {
                        String cleanAddr = addr.trim();
                        ConversationEntity conv = smsDao.getConversationEntityByAddress(cleanAddr);
                        String contactName = getContactName(cleanAddr);
                        boolean isContact = contactName != null && !contactName.isEmpty() && !contactName.equals(cleanAddr);
                        Message lastMsgEntity = smsDao.getLastMessageForAddressSync(cleanAddr);
                        String lastMsgText = (lastMsgEntity != null && lastMsgEntity.text != null) ? lastMsgEntity.text : "";
                        com.example.uniquemessage.data.classification.ClassificationResult result = ConversationClassifier.classifyThreadDetailed(cleanAddr, lastMsgText, isContact);
                        String newClassification = result.getLegacyClassification();

                        // OTP lifecycle check: If OTP category and latest message is > 1 hour old, move to BIN
                        if (result.getCategory() == com.example.uniquemessage.data.classification.SmsCategory.OTP && (conv == null || !conv.userOverride)) {
                            long latestDate = (lastMsgEntity != null) ? lastMsgEntity.date : (conv != null ? conv.lastUpdated : System.currentTimeMillis());
                            if (latestDate > 0 && (System.currentTimeMillis() - latestDate) >= OTP_EXPIRATION_MS) {
                                newClassification = Message.CLASSIFICATION_BIN;
                            }
                        }

                        long movedTime = Message.CLASSIFICATION_BIN.equals(newClassification) ? System.currentTimeMillis() : 0L;
                        String prevClassification = conv != null ? conv.classification : "None";
                        boolean wasReclassified = false;
                        String reason;

                        if (conv != null && conv.userOverride) {
                            newClassification = conv.classification;
                            reason = "User override active (userOverride == true)";
                            wasReclassified = false;
                        } else {
                            reason = result.getExplanation();
                            wasReclassified = (conv == null) || !newClassification.equals(conv.classification);

                            if (conv == null) {
                                conv = new ConversationEntity(
                                        cleanAddr,
                                        0,
                                        contactName != null ? contactName : cleanAddr,
                                        newClassification,
                                        false,
                                        System.currentTimeMillis(),
                                        movedTime,
                                        result.getCategoryDisplayName(),
                                        Message.CLASSIFICATION_IMPORTANT.equals(newClassification),
                                        result.getConfidenceScore(),
                                        result.getMatchedSender(),
                                        String.join(", ", result.getMatchedKeywords()),
                                        String.join(", ", result.getRegexMatches()),
                                        result.getExplanation()
                                );
                            } else {
                                conv.classification = newClassification;
                                conv.primaryCategory = result.getCategoryDisplayName();
                                conv.isImportant = Message.CLASSIFICATION_IMPORTANT.equals(newClassification);
                                conv.confidenceScore = result.getConfidenceScore();
                                conv.matchedSender = result.getMatchedSender();
                                conv.matchedKeywords = String.join(", ", result.getMatchedKeywords());
                                conv.regexMatches = String.join(", ", result.getRegexMatches());
                                conv.explanation = result.getExplanation();
                                conv.movedToBinTime = movedTime;
                            }
                            smsDao.insertOrUpdateConversation(conv);
                            smsDao.updateClassificationForAddress(cleanAddr, newClassification, movedTime);
                        }

                        Log.d("SmsRepository", "[CONVERSATION_PERSISTENCE]\n" +
                                "Address: " + cleanAddr + "\n" +
                                "Provider: " + (result.getMatchedSender() != null && !result.getMatchedSender().isEmpty() ? result.getMatchedSender() : cleanAddr) + "\n" +
                                "Previous Classification: " + prevClassification + "\n" +
                                "New Classification: " + newClassification + "\n" +
                                "Reason: " + reason + "\n" +
                                "Was Reclassified: " + (wasReclassified ? "YES" : "NO"));
                    }
                }
            }
        } catch (Exception e) {
            Log.e("SmsRepository", "Error reclassifying conversations", e);
        }
    }

    public void moveConversationToBin(String address) {
        if (address == null || address.isEmpty()) return;
        new Thread(() -> {
            long now = System.currentTimeMillis();
            smsDao.updateConversationClassification(address, Message.CLASSIFICATION_BIN, true, now);
            smsDao.updateClassificationForAddress(address, Message.CLASSIFICATION_BIN, now);
        }).start();
    }

    public void restoreConversationToImportant(String address) {
        if (address == null || address.isEmpty()) return;
        new Thread(() -> {
            smsDao.updateConversationClassification(address, Message.CLASSIFICATION_IMPORTANT, true, 0L);
            smsDao.updateClassificationForAddress(address, Message.CLASSIFICATION_IMPORTANT, 0L);
        }).start();
    }

    public void deleteConversation(String address) {
        if (address == null || address.isEmpty()) return;
        new Thread(() -> {
            try {
                SmsDeletionManager.deleteConversationFromSystem(context, address);
            } catch (Throwable t) {
                t.printStackTrace();
            }
            smsDao.deleteMessagesForAddress(address);
            smsDao.deleteConversationEntity(address);
        }).start();
    }

    public void emptyBin() {
        new Thread(() -> {
            try {
                List<String> binAddresses = smsDao.getBinConversationAddressesSync();
                SmsDeletionManager.deleteBinConversationsFromSystem(context, binAddresses);
            } catch (Throwable t) {
                t.printStackTrace();
            }
            smsDao.deleteBinMessages();
            smsDao.deleteBinConversations();
        }).start();
    }

    public void moveToBin(Message message) {
        if (message == null) return;
        if (message.address != null && !message.address.isEmpty()) {
            moveConversationToBin(message.address);
        }
    }

    public void restoreToImportant(Message message) {
        if (message == null) return;
        if (message.address != null && !message.address.isEmpty()) {
            restoreConversationToImportant(message.address);
        }
    }

    public void scheduleBinCleanupWork() {
        try {
            PeriodicWorkRequest workRequest = new PeriodicWorkRequest.Builder(
                    BinCleanupWorker.class,
                    1,
                    TimeUnit.DAYS
            ).build();

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    "bin_cleanup_work",
                    ExistingPeriodicWorkPolicy.KEEP,
                    workRequest
            );
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public String getContactName(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isEmpty()) return "";
        Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber));
        String[] projection = new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME};
        Cursor cursor = context.getContentResolver().query(uri, projection, null, null, null);
        String contactName = phoneNumber;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                contactName = cursor.getString(0);
            }
            cursor.close();
        }
        return contactName;
    }

    public String getInitials(String nameOrPhone) {
        if (nameOrPhone == null || nameOrPhone.isEmpty()) return "?";
        // If it starts with +, it's probably just a phone number and not resolved
        if (nameOrPhone.startsWith("+") || nameOrPhone.matches(".*\\d.*")) {
            return "#";
        }
        return String.valueOf(nameOrPhone.charAt(0)).toUpperCase(Locale.getDefault());
    }

    public int getAvatarColor(String address) {
        // Simple hash-based color mapping could go here.
        // Returning a default color for now.
        return android.graphics.Color.parseColor("#9C27B0"); // R.color.avatar_purple equivalent
    }

    public void insertMessage(Message message) {
        new Thread(() -> {
            if (message.address != null && !message.address.isEmpty()) {
                ConversationEntity conv = smsDao.getConversationEntityByAddress(message.address);
                if (conv != null && conv.userOverride) {
                    message.classification = conv.classification;
                    conv.lastUpdated = Math.max(conv.lastUpdated, message.date);
                    smsDao.insertOrUpdateConversation(conv);
                } else {
                    String contactName = getContactName(message.address);
                    boolean isContact = contactName != null && !contactName.isEmpty() && !contactName.equals(message.address);
                    com.example.uniquemessage.data.classification.ClassificationResult result = ConversationClassifier.classifyThreadDetailed(message.address, message.text, isContact);
                    String classification = result.getLegacyClassification();
                    message.classification = classification;

                    ConversationEntity newConv = new ConversationEntity(
                            message.address,
                            0,
                            contactName != null ? contactName : message.address,
                            classification,
                            false,
                            message.date,
                            Message.CLASSIFICATION_BIN.equals(classification) ? System.currentTimeMillis() : 0L,
                            result.getCategoryDisplayName(),
                            result.isImportant(),
                            result.getConfidenceScore(),
                            result.getMatchedSender(),
                            String.join(", ", result.getMatchedKeywords()),
                            String.join(", ", result.getRegexMatches()),
                            result.getExplanation()
                    );
                    smsDao.insertOrUpdateConversation(newConv);
                }
            } else if (message.classification == null || message.classification.isEmpty()) {
                MessageClassifier.classify(message);
            }
            smsDao.insertMessage(message);
        }).start();
    }

    public void updateTranslation(Message message, String lang, String text, int status) {
        new Thread(() -> {
            if (message == null) return;
            if (message.id > 0) {
                smsDao.updateTranslation(message.id, lang, text, status);
            }
            if (message.smsId > 0) {
                smsDao.updateTranslationBySmsId(message.smsId, lang, text, status);
            }
            if (message.text != null && !message.text.isEmpty()) {
                smsDao.updateTranslationByText(message.text, lang, text, status);
            }
        }).start();
    }

    public String getCachedTranslation(String smsText) {
        return smsDao.getCachedTranslation(smsText);
    }
}
