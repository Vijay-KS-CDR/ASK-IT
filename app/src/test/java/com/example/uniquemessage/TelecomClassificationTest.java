package com.example.uniquemessage;

import com.example.uniquemessage.data.classification.ClassificationResult;
import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import com.example.uniquemessage.data.classification.SenderAnalyzer;
import com.example.uniquemessage.data.classification.SmsCategory;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class TelecomClassificationTest {

    private HybridConversationClassifier classifier;
    private SenderAnalyzer senderAnalyzer;

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
        classifier = new HybridConversationClassifier();
        senderAnalyzer = new SenderAnalyzer();
    }

    @Test
    public void testAirtelSenderNormalizationAndClassification() {
        String address = "AT-650003-P";
        SenderAnalyzer.SenderMatch match = senderAnalyzer.analyzeSender(address, false);
        assertEquals("Airtel", match.providerName);
        assertEquals(SmsCategory.TELECOM, match.category);

        ClassificationResult result = classifier.classifyThread(address, "Recharge plan expired", false);
        assertEquals("Airtel", result.getMatchedSender());
        assertEquals(SmsCategory.TELECOM, result.getCategory());
        assertFalse("Telecom sender must be BIN", result.isImportant());
        assertEquals(Message.CLASSIFICATION_BIN, result.getLegacyClassification());
    }

    @Test
    public void testVmAirtelSenderClassification() {
        String address = "VM-AIRTEL";
        ClassificationResult result = classifier.classifyThread(address, "Unlimited calling offer available now", false);
        assertEquals("Airtel", result.getMatchedSender());
        assertEquals(SmsCategory.TELECOM, result.getCategory());
        assertEquals(Message.CLASSIFICATION_BIN, result.getLegacyClassification());
    }

    @Test
    public void testJioSenderClassification() {
        String address = "JD-JIO";
        ClassificationResult result = classifier.classifyThread(address, "Jio 5G Data Pack active", false);
        assertEquals("Jio", result.getMatchedSender());
        assertEquals(SmsCategory.TELECOM, result.getCategory());
        assertEquals(Message.CLASSIFICATION_BIN, result.getLegacyClassification());
    }

    @Test
    public void testBsnlSenderClassification() {
        String address = "VK-BSNL";
        ClassificationResult result = classifier.classifyThread(address, "BSNL bill generated for account 100234", false);
        assertEquals("BSNL", result.getMatchedSender());
        assertEquals(SmsCategory.TELECOM, result.getCategory());
        assertEquals(Message.CLASSIFICATION_BIN, result.getLegacyClassification());
    }

    @Test
    public void testViSenderClassification() {
        String address = "AD-VI";
        ClassificationResult result = classifier.classifyThread(address, "Vi Hero Unlimited Pack active", false);
        assertEquals("Vi", result.getMatchedSender());
        assertEquals(SmsCategory.TELECOM, result.getCategory());
        assertEquals(Message.CLASSIFICATION_BIN, result.getLegacyClassification());
    }
}
