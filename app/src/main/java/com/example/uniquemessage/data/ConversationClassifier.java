package com.example.uniquemessage.data;

import com.example.uniquemessage.data.classification.ClassificationResult;
import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import com.example.uniquemessage.data.classification.SenderAnalyzer;

/**
 * Priority-Based Conversation Classifier for Askit Android App.
 * Delegates thread classification to HybridConversationClassifier.
 */
public class ConversationClassifier {

    private static final HybridConversationClassifier HYBRID_ENGINE = new HybridConversationClassifier();

    public static String classifyConversation(String address, String sampleBody, boolean isContact) {
        ClassificationResult result = HYBRID_ENGINE.classifyThread(address, sampleBody, isContact);
        return result.getLegacyClassification();
    }

    public static ClassificationResult classifyThreadDetailed(String address, String sampleBody, boolean isContact) {
        return HYBRID_ENGINE.classifyThread(address, sampleBody, isContact);
    }

    public static ClassificationResult classifyThreadLocalOnly(String address, String sampleBody, boolean isContact) {
        return HYBRID_ENGINE.classifyThreadLocalOnly(address, sampleBody, isContact);
    }

    public static String stripSenderPrefix(String address) {
        return SenderAnalyzer.stripSenderPrefix(address);
    }
}
