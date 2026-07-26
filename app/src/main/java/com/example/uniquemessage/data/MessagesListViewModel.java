package com.example.uniquemessage.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.uniquemessage.Conversation;

import java.util.List;

import com.example.uniquemessage.Message;

public class MessagesListViewModel extends AndroidViewModel {
    private final SmsRepository repository;
    private final LiveData<List<Conversation>> allConversations;
    private final LiveData<List<Conversation>> importantConversations;
    private final LiveData<List<Conversation>> binConversations;
    private final LiveData<List<Message>> binMessages;

    public MessagesListViewModel(@NonNull Application application) {
        super(application);
        repository = new SmsRepository(application);
        allConversations = repository.getAllConversations();
        importantConversations = repository.getAllConversationsByClassification(Message.CLASSIFICATION_IMPORTANT);
        binConversations = repository.getAllConversationsByClassification(Message.CLASSIFICATION_BIN);
        binMessages = repository.getBinMessages();
    }

    public LiveData<List<Conversation>> getAllConversations() {
        return allConversations;
    }

    public LiveData<List<Conversation>> getImportantConversations() {
        return importantConversations;
    }

    public LiveData<List<Conversation>> getBinConversations() {
        return binConversations;
    }

    public LiveData<List<Message>> getBinMessages() {
        return binMessages;
    }

    public void moveConversationToBin(String address) {
        repository.moveConversationToBin(address);
    }

    public void restoreConversationToImportant(String address) {
        repository.restoreConversationToImportant(address);
    }

    public void deleteConversation(String address) {
        repository.deleteConversation(address);
    }

    public void emptyBin() {
        repository.emptyBin();
    }

    public void moveToBin(Message message) {
        repository.moveToBin(message);
    }

    public void restoreToImportant(Message message) {
        repository.restoreToImportant(message);
    }

    public void syncSmsDatabase() {
        repository.syncSmsDatabase();
    }

    public String getContactName(String address) {
        return repository.getContactName(address);
    }
}
