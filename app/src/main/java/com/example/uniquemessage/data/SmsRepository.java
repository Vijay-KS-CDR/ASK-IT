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
            long maxDate = smsDao.getMaxDate();

            ContentResolver cr = context.getContentResolver();
            String selection = null;
            String[] selectionArgs = null;
            
            if (maxDate > 0) {
                selection = Telephony.Sms.DATE + " > ?";
                selectionArgs = new String[]{String.valueOf(maxDate)};
            }

            Cursor cursor = cr.query(Telephony.Sms.CONTENT_URI, null, selection, selectionArgs, Telephony.Sms.DEFAULT_SORT_ORDER);

            if (cursor != null && cursor.moveToFirst()) {
                List<Message> messagesToInsert = new ArrayList<>();
                SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
                int idIndex = cursor.getColumnIndex(Telephony.Sms._ID);
                int addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS);
                int dateIndex = cursor.getColumnIndex(Telephony.Sms.DATE);
                int bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY);
                int typeIndex = cursor.getColumnIndex(Telephony.Sms.TYPE);
                int threadIdIndex = cursor.getColumnIndex(Telephony.Sms.THREAD_ID);

                do {
                    long smsId = idIndex != -1 ? cursor.getLong(idIndex) : 0;
                    String address = addressIndex != -1 ? cursor.getString(addressIndex) : "";
                    long date = dateIndex != -1 ? cursor.getLong(dateIndex) : 0;
                    String body = bodyIndex != -1 ? cursor.getString(bodyIndex) : "";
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
                        
                        // Conversation-level classification & user override check
                        ConversationEntity conv = smsDao.getConversationEntityByAddress(address);
                        String classification;
                        if (conv != null && conv.userOverride) {
                            classification = conv.classification;
                            conv.lastUpdated = Math.max(conv.lastUpdated, date);
                            smsDao.insertOrUpdateConversation(conv);
                        } else {
                            String contactName = getContactName(address);
                            boolean isContact = contactName != null && !contactName.isEmpty() && !contactName.equals(address);
                            classification = ConversationClassifier.classifyConversation(address, body, isContact);

                            long movedTime = Message.CLASSIFICATION_BIN.equals(classification) ? System.currentTimeMillis() : 0L;
                            ConversationEntity newConv = new ConversationEntity(
                                    address,
                                    threadId,
                                    contactName != null ? contactName : address,
                                    classification,
                                    false,
                                    date,
                                    movedTime
                            );
                            smsDao.insertOrUpdateConversation(newConv);
                        }

                        msg.classification = classification;
                        messagesToInsert.add(msg);
                    }
                } while (cursor.moveToNext());

                cursor.close();
                if (!messagesToInsert.isEmpty()) {
                    smsDao.insertMessages(messagesToInsert);
                }
            }

            // Backfill conversation entities for any addresses currently missing in conversations table
            try {
                List<String> addresses = smsDao.getAllMessageAddressesSync();
                if (addresses != null) {
                    for (String addr : addresses) {
                        if (addr != null && !addr.isEmpty()) {
                            ConversationEntity conv = smsDao.getConversationEntityByAddress(addr);
                            if (conv == null) {
                                String contactName = getContactName(addr);
                                boolean isContact = contactName != null && !contactName.isEmpty() && !contactName.equals(addr);
                                String classification = ConversationClassifier.classifyConversation(addr, "", isContact);
                                long movedTime = Message.CLASSIFICATION_BIN.equals(classification) ? System.currentTimeMillis() : 0L;
                                ConversationEntity newConv = new ConversationEntity(
                                        addr,
                                        0,
                                        contactName != null ? contactName : addr,
                                        classification,
                                        false,
                                        System.currentTimeMillis(),
                                        movedTime
                                );
                                smsDao.insertOrUpdateConversation(newConv);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            reclassifyAllConversations();
        }).start();
    }

    public void reclassifyAllConversations() {
        try {
            List<ConversationEntity> list = smsDao.getNonOverriddenConversationsSync();
            if (list != null) {
                for (ConversationEntity conv : list) {
                    if (conv != null && !conv.userOverride && conv.address != null && !conv.address.isEmpty()) {
                        String contactName = getContactName(conv.address);
                        boolean isContact = contactName != null && !contactName.isEmpty() && !contactName.equals(conv.address);
                        String newClassification = ConversationClassifier.classifyConversation(conv.address, "", isContact);

                        if (!newClassification.equals(conv.classification)) {
                            conv.classification = newClassification;
                            conv.movedToBinTime = Message.CLASSIFICATION_BIN.equals(newClassification) ? System.currentTimeMillis() : 0L;
                            smsDao.insertOrUpdateConversation(conv);
                            smsDao.updateClassificationForAddress(conv.address, newClassification, conv.movedToBinTime);
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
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
                    String classification = ConversationClassifier.classifyConversation(message.address, message.text, isContact);
                    message.classification = classification;

                    ConversationEntity newConv = new ConversationEntity(
                            message.address,
                            0,
                            contactName != null ? contactName : message.address,
                            classification,
                            false,
                            message.date,
                            Message.CLASSIFICATION_BIN.equals(classification) ? System.currentTimeMillis() : 0L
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
