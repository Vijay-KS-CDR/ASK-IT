package com.example.uniquemessage;

import com.example.uniquemessage.data.ConversationClassifier;
import com.example.uniquemessage.data.ConversationEntity;

import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PriorityConversationClassifierTest {

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
    }

    @Test
    public void testPrefixStripping() {
        assertEquals("HDFCBK", ConversationClassifier.stripSenderPrefix("VM-HDFCBK"));
        assertEquals("CANBNK", ConversationClassifier.stripSenderPrefix("VK-CANBNK"));
        assertEquals("SBIINB", ConversationClassifier.stripSenderPrefix("AX-SBIINB"));
        assertEquals("TNEB", ConversationClassifier.stripSenderPrefix("JD-TNEB"));
    }

    @Test
    public void testBankPrefixMatching() {
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("VM-HDFCBK", "Transaction of Rs. 500 completed", false));
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("VK-CANBNK", "Rs. 2000 debited from A/C", false));
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("AX-SBIINB", "Your SBI balance is Rs 10000", false));
    }

    @Test
    public void testBankPromotionalContentPriority() {
        // Trusted bank sender receiving promotional message body MUST still be classified as IMPORTANT!
        String classification = ConversationClassifier.classifyConversation("VM-CANBNK", "Get 50% discount cashback offer on credit card now!", false);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, classification);
    }

    @Test
    public void testGovernmentSenders() {
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("JD-UIDAI", "Your Aadhaar authentication was successful", false));
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("VK-TNEB", "Electricity bill statement for connection", false));
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("AX-DIGLKR", "DigiLocker security alert", false));
    }

    @Test
    public void testDeliverySenders() {
        assertEquals(Message.CLASSIFICATION_BIN, ConversationClassifier.classifyConversation("AMAZON", "Your package is out for delivery", false));
        assertEquals(Message.CLASSIFICATION_BIN, ConversationClassifier.classifyConversation("VM-BLUEDT", "Shipment delivery update", false));
    }

    @Test
    public void testAuthSenders() {
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("GOOGLE", "Your Google verification code is 123456", false));
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("GITHUB", "Security alert: new sign in", false));
    }

    @Test
    public void testPersonalNumbers() {
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("+919876543210", "Are we still meeting?", false));
        assertEquals(Message.CLASSIFICATION_IMPORTANT, ConversationClassifier.classifyConversation("9876543210", "Call me when free", false));
    }

    @Test
    public void testPurePromotions() {
        assertEquals(Message.CLASSIFICATION_BIN, ConversationClassifier.classifyConversation("MYNTRA", "Big Fashion Festival! 70% off sale shop now", false));
        assertEquals(Message.CLASSIFICATION_BIN, ConversationClassifier.classifyConversation("DOMINO", "50% off pizza coupon code PIZZA50", false));
        assertEquals(Message.CLASSIFICATION_BIN, ConversationClassifier.classifyConversation("CASINO", "Win free crypto prize lottery now!", false));
    }

    @Test
    public void testUserOverridePreservation() {
        ConversationEntity entity = new ConversationEntity(
                "MYNTRA",
                101,
                "Myntra",
                Message.CLASSIFICATION_IMPORTANT,
                true, // User override active
                System.currentTimeMillis(),
                0L
        );
        assertTrue(entity.userOverride);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, entity.classification);
    }
}
