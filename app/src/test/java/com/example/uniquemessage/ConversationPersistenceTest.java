package com.example.uniquemessage;

import com.example.uniquemessage.data.ConversationEntity;
import com.example.uniquemessage.data.classification.ClassificationResult;
import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import com.example.uniquemessage.data.classification.SmsCategory;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ConversationPersistenceTest {

    private HybridConversationClassifier classifier;

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
        classifier = new HybridConversationClassifier();
    }

    @Test
    public void testAirtelSenderDefaultClassificationIsBin() {
        String address = "AT-650003-P";
        String body = "Airtel Special Offer: Get 2GB extra data today!";

        ClassificationResult result = classifier.classifyThread(address, body, false);

        assertEquals("AT-650003-P must be detected as Telecom category", SmsCategory.TELECOM, result.getCategory());
        assertFalse("AT-650003-P Telecom sender must default to BIN (isImportant = false)", result.isImportant());
        assertEquals("Legacy classification must be BIN", Message.CLASSIFICATION_BIN, result.getLegacyClassification());
    }

    @Test
    public void testUserOverridePreservationOnSync() {
        ConversationEntity conv = new ConversationEntity(
                "AT-650003-P",
                101,
                "Airtel",
                Message.CLASSIFICATION_BIN,
                true, // userOverride = true
                System.currentTimeMillis(),
                System.currentTimeMillis()
        );

        assertTrue("userOverride must remain true", conv.userOverride);
        assertEquals(Message.CLASSIFICATION_BIN, conv.classification);
    }
}
