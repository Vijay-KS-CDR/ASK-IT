package com.example.uniquemessage;

import com.example.uniquemessage.data.classification.ClassificationResult;
import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import com.example.uniquemessage.data.classification.SmsCategory;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HybridSmartInboxTest {

    private HybridConversationClassifier classifier;

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
        classifier = new HybridConversationClassifier();
    }

    @Test
    public void testClassifyThreadLocalOnlyZeroAiCalls() {
        // Banks -> IMPORTANT
        ClassificationResult bankRes = classifier.classifyThreadLocalOnly("HDFCBK", "Rs 1250 debited from A/C XX4589", false);
        assertEquals(SmsCategory.BANKING, bankRes.getCategory());
        assertTrue(bankRes.isImportant());
        assertFalse(bankRes.isAiVerified());

        // Govt -> IMPORTANT
        ClassificationResult govtRes = classifier.classifyThreadLocalOnly("JD-UIDAI", "Your Aadhaar authentication was successful", false);
        assertEquals(SmsCategory.GOVERNMENT, govtRes.getCategory());
        assertTrue(govtRes.isImportant());
        assertFalse(govtRes.isAiVerified());

        // Telecom -> BIN
        ClassificationResult telecomRes = classifier.classifyThreadLocalOnly("AT-650003-P", "Airtel Recharge pack Rs 299 expired", false);
        assertEquals(SmsCategory.TELECOM, telecomRes.getCategory());
        assertFalse(telecomRes.isImportant());
        assertFalse(telecomRes.isAiVerified());

        // Delivery -> BIN
        ClassificationResult deliveryRes = classifier.classifyThreadLocalOnly("AMAZON", "Your order has been shipped via BlueDart", false);
        assertEquals(SmsCategory.SHOPPING, deliveryRes.getCategory());
        assertFalse(deliveryRes.isImportant());
        assertFalse(deliveryRes.isAiVerified());
    }

    @Test
    public void testKnownProviderLocalScoreThreshold() {
        ClassificationResult result = classifier.classifyThread("AX-DIGLKR", "DigiLocker document verification update", false);
        assertEquals(SmsCategory.GOVERNMENT, result.getCategory());
        assertTrue(result.isImportant());
        assertTrue("Known provider must match locally with high confidence", result.getConfidenceScore() >= 70);
    }
}
