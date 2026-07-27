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

public class StaleDbMigrationTest {

    private HybridConversationClassifier classifier;

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
        classifier = new HybridConversationClassifier();
    }

    @Test
    public void testStaleImportantConversationMigrationToBin() {
        String address = "AT-650003-P";
        String body = "Airtel Special Offer: Unlimited call & data pack active";

        // Simulating stale DB record with old 'IMPORTANT' classification
        ConversationEntity staleConv = new ConversationEntity(
                address,
                101,
                "Airtel",
                Message.CLASSIFICATION_IMPORTANT, // Stale classification
                false, // userOverride = false
                System.currentTimeMillis(),
                0L
        );

        ClassificationResult computed = classifier.classifyThreadLocalOnly(address, body, false);
        assertEquals(SmsCategory.TELECOM, computed.getCategory());
        assertEquals(Message.CLASSIFICATION_BIN, computed.getLegacyClassification());

        // Perform migration logic
        if (!staleConv.userOverride && !computed.getLegacyClassification().equals(staleConv.classification)) {
            staleConv.classification = computed.getLegacyClassification();
            staleConv.isImportant = computed.isImportant();
        }

        assertEquals("Stale conversation must migrate to BIN", Message.CLASSIFICATION_BIN, staleConv.classification);
        assertFalse("isImportant must become false", staleConv.isImportant);
    }

    @Test
    public void testUserOverrideBlocksMigration() {
        String address = "AT-650003-P";
        String body = "Airtel Special Offer: Unlimited call & data pack active";

        // User explicitly pinned to IMPORTANT
        ConversationEntity overrideConv = new ConversationEntity(
                address,
                101,
                "Airtel",
                Message.CLASSIFICATION_IMPORTANT,
                true, // userOverride = true
                System.currentTimeMillis(),
                0L
        );

        ClassificationResult computed = classifier.classifyThreadLocalOnly(address, body, false);

        if (!overrideConv.userOverride && !computed.getLegacyClassification().equals(overrideConv.classification)) {
            overrideConv.classification = computed.getLegacyClassification();
        }

        assertEquals("User overridden conversation must remain IMPORTANT", Message.CLASSIFICATION_IMPORTANT, overrideConv.classification);
        assertTrue("userOverride must remain true", overrideConv.userOverride);
    }
}
