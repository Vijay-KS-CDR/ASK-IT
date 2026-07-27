package com.example.uniquemessage.data;

import android.app.Application;
import android.telephony.SmsManager;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.uniquemessage.Message;
import com.example.uniquemessage.ai.TranslationRepository;
import com.example.uniquemessage.ai.TranslationService;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatViewModel extends AndroidViewModel {
    private final SmsRepository repository;
    private String currentAddress;

    private final TranslationRepository translationRepository;

    public ChatViewModel(@NonNull Application application) {
        super(application);
        repository = new SmsRepository(application);
        translationRepository = TranslationRepository.getInstance(application);
    }

    public void init(String address) {
        this.currentAddress = address;
    }

    public LiveData<List<Message>> getMessages() {
        return repository.getMessagesForAddress(currentAddress);
    }

    public void translateMessage(Message message) {
        if (message == null || message.text == null || message.text.trim().isEmpty()) return;

        if (!com.example.uniquemessage.ai.TranslationService.DEVELOPMENT_MODE && message.translationStatus == Message.STATUS_SUCCESS && message.translatedText != null && !message.translatedText.isEmpty()) {
            return;
        }

        message.translationStatus = Message.STATUS_LOADING;
        message.translatedLanguage = "தமிழில்";
        message.translatedText = "தமிழில் மொழிபெயர்க்கப்படுகிறது...";

        translationRepository.translateToTamil(message.text, new TranslationService.TranslationCallback() {
            @Override
            public void onLoading() {
                message.translationStatus = Message.STATUS_LOADING;
                message.translatedLanguage = "தமிழில்";
                message.translatedText = "தமிழில் மொழிபெயர்க்கப்படுகிறது...";
                repository.updateTranslation(message, "தமிழில்", "தமிழில் மொழிபெயர்க்கப்படுகிறது...", Message.STATUS_LOADING);
            }

            @Override
            public void onSuccess(String translatedText) {
                message.translationStatus = Message.STATUS_SUCCESS;
                message.translatedLanguage = "தமிழில்";
                message.translatedText = translatedText;
                repository.updateTranslation(message, "தமிழில்", translatedText, Message.STATUS_SUCCESS);
            }

            @Override
            public void onError(String errorMessage) {
                String errorStr = (errorMessage != null && !errorMessage.isEmpty()) ? errorMessage : "மொழிபெயர்ப்பு தற்போது கிடைக்கவில்லை.";
                message.translationStatus = Message.STATUS_ERROR;
                message.translatedLanguage = "தமிழில்";
                message.translatedText = errorStr;
                repository.updateTranslation(message, "தமிழில்", errorStr, Message.STATUS_ERROR);
            }
        });
    }

    public void explainMessage(Message message) {
        if (message == null || message.text == null || message.text.trim().isEmpty()) return;

        message.translationStatus = Message.STATUS_LOADING;
        message.translatedLanguage = "விளக்கம்";
        message.translatedText = "விளக்கம் பெறப்படுகிறது...";

        translationRepository.explainInTamil(message.text, new TranslationService.TranslationCallback() {
            @Override
            public void onLoading() {
                message.translationStatus = Message.STATUS_LOADING;
                message.translatedLanguage = "விளக்கம்";
                message.translatedText = "விளக்கம் பெறப்படுகிறது...";
                repository.updateTranslation(message, "விளக்கம்", "விளக்கம் பெறப்படுகிறது...", Message.STATUS_LOADING);
            }

            @Override
            public void onSuccess(String explainedText) {
                message.translationStatus = Message.STATUS_SUCCESS;
                message.translatedLanguage = "விளக்கம்";
                message.translatedText = explainedText;
                repository.updateTranslation(message, "விளக்கம்", explainedText, Message.STATUS_SUCCESS);
            }

            @Override
            public void onError(String errorMessage) {
                String errorStr = (errorMessage != null && !errorMessage.isEmpty()) ? errorMessage : "விளக்கம் பெற முடியவில்லை.";
                message.translationStatus = Message.STATUS_ERROR;
                message.translatedLanguage = "விளக்கம்";
                message.translatedText = errorStr;
                repository.updateTranslation(message, "விளக்கம்", errorStr, Message.STATUS_ERROR);
            }
        });
    }

    public void translateAllMessages(List<Message> messages) {
        if (messages == null) return;
        for (Message m : messages) {
            if (m.translationStatus == Message.STATUS_NONE && m.text != null && !m.text.trim().isEmpty()) {
                translateMessage(m);
            }
        }
    }

    public void sendMessage(android.content.Context context, String text) {
        if (currentAddress == null || text == null || text.trim().isEmpty()) return;
        String messageText = text.trim();

        try {
            SmsManager smsManager;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                smsManager = context.getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }

            android.content.Intent sentIntent = new android.content.Intent("com.example.uniquemessage.SMS_SENT");
            int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
            }
            android.app.PendingIntent sentPI = android.app.PendingIntent.getBroadcast(context.getApplicationContext(), 0, sentIntent, flags);

            java.util.ArrayList<String> parts = smsManager.divideMessage(messageText);
            if (parts.size() > 1) {
                java.util.ArrayList<android.app.PendingIntent> sentIntents = new java.util.ArrayList<>();
                for (int i = 0; i < parts.size(); i++) {
                    sentIntents.add(sentPI);
                }
                smsManager.sendMultipartTextMessage(currentAddress, null, parts, sentIntents, null);
            } else {
                smsManager.sendTextMessage(currentAddress, null, messageText, sentPI, null);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        saveSentSmsToSystemAndRoom(context, currentAddress, messageText);
    }

    private void saveSentSmsToSystemAndRoom(android.content.Context context, String address, String text) {
        new Thread(() -> {
            long date = System.currentTimeMillis();
            try {
                android.content.ContentValues values = new android.content.ContentValues();
                values.put(android.provider.Telephony.Sms.Sent.ADDRESS, address);
                values.put(android.provider.Telephony.Sms.Sent.BODY, text);
                values.put(android.provider.Telephony.Sms.Sent.DATE, date);
                values.put(android.provider.Telephony.Sms.Sent.READ, 1);
                values.put(android.provider.Telephony.Sms.Sent.TYPE, android.provider.Telephony.Sms.MESSAGE_TYPE_SENT);
                context.getContentResolver().insert(android.provider.Telephony.Sms.Sent.CONTENT_URI, values);
            } catch (Exception e) {
                e.printStackTrace();
            }

            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
            String timeStr = timeFormat.format(new Date(date));
            Message msg = new Message(Message.TYPE_OUTGOING, text, timeStr, repository.getInitials(address), repository.getAvatarColor(address));
            msg.address = address;
            msg.date = date;
            msg.smsId = 0;
            repository.insertMessage(msg);
        }).start();
    }

    public void sendAttachmentMessage(String uri, String type) {
        if (currentAddress == null) return;

        long date = System.currentTimeMillis();
        String timeStr = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(date));
        
        Message msg = new Message(Message.TYPE_OUTGOING, "", timeStr, repository.getInitials(currentAddress), repository.getAvatarColor(currentAddress));
        msg.address = currentAddress;
        msg.date = date;
        msg.smsId = 0;
        msg.attachmentUri = uri;
        msg.attachmentType = type;

        repository.insertMessage(msg);
    }

    public void moveToBin(Message message) {
        repository.moveToBin(message);
    }

    public void restoreToImportant(Message message) {
        repository.restoreToImportant(message);
    }
}
