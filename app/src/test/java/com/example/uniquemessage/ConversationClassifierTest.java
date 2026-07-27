package com.example.uniquemessage;

import com.example.uniquemessage.data.ConversationClassifier;
import com.example.uniquemessage.data.ConversationEntity;

import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ConversationClassifierTest {

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
    }

    @Test
    public void testBankConversationClassification() {
        String classification = ConversationClassifier.classifyConversation("HDFCBK", "Rs. 1250 debited from A/C XX4589", false);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, classification);
    }

    @Test
    public void testDeliveryConversationClassification() {
        String classification = ConversationClassifier.classifyConversation("AMAZON", "Your order has been shipped via BlueDart", false);
        assertEquals(Message.CLASSIFICATION_BIN, classification);
    }

    @Test
    public void testPromotionalConversationClassification() {
        String classification = ConversationClassifier.classifyConversation("MYNTRA", "50% off on all clothing sale! Shop now!", false);
        assertEquals(Message.CLASSIFICATION_BIN, classification);
    }

    @Test
    public void testFoodPromotionClassification() {
        String classification = ConversationClassifier.classifyConversation("DOMINOS", "Get free pizza on your next order! Coupon code PIZZA50", false);
        assertEquals(Message.CLASSIFICATION_BIN, classification);
    }

    @Test
    public void testPersonalContactClassification() {
        String classification = ConversationClassifier.classifyConversation("+919876543210", "Hey there, see you tomorrow", true);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, classification);
    }

    @Test
    public void testUserOverridePreservation() {
        ConversationEntity entity = new ConversationEntity(
                "MYNTRA",
                101,
                "Myntra",
                Message.CLASSIFICATION_IMPORTANT, // User moved to Important
                true, // User Override active
                System.currentTimeMillis(),
                0L
        );

        assertTrue(entity.userOverride);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, entity.classification);
    }
}
