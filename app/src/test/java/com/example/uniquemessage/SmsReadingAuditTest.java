package com.example.uniquemessage;

import com.example.uniquemessage.data.ConversationClassifier;
import com.example.uniquemessage.data.ConversationEntity;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SmsReadingAuditTest {

    @Test
    public void testExistingMessagesCanBeClassified() {
        Message msg = new Message(Message.TYPE_INCOMING, "Your HDFC Bank account credited by Rs 5000", "10:00 AM", "HDFC", 0);
        msg.address = "HDFCBK";
        msg.date = System.currentTimeMillis();

        String classification = ConversationClassifier.classifyConversation(msg.address, msg.text, false);
        msg.classification = classification;

        assertEquals(Message.CLASSIFICATION_IMPORTANT, msg.classification);
        assertEquals("HDFCBK", msg.address);
    }

    @Test
    public void testConversationEntityBackfillCreation() {
        String address = "9876543210";
        String sampleText = "Hello buddy";
        boolean isContact = true;

        String classification = ConversationClassifier.classifyConversation(address, sampleText, isContact);
        ConversationEntity entity = new ConversationEntity(
                address,
                0,
                "Friend",
                classification,
                false,
                System.currentTimeMillis(),
                0L
        );

        assertNotNull(entity);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, entity.classification);
        assertEquals("9876543210", entity.address);
    }
}
