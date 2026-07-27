package com.example.uniquemessage;

import com.example.uniquemessage.data.classification.ClassificationResult;
import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import com.example.uniquemessage.data.classification.SmsCategory;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RootCauseFixesTest {

    private HybridConversationClassifier classifier;

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
        classifier = new HybridConversationClassifier();
    }

    @Test
    public void testAirtelTelecomIsBin() {
        ClassificationResult result = classifier.classifyThread("AT-650003-P", "Airtel Special Offer recharge plan due today", false);
        assertEquals(SmsCategory.TELECOM, result.getCategory());
        assertFalse("AT-650003-P Airtel must be classified as BIN", result.isImportant());
        assertEquals(Message.CLASSIFICATION_BIN, result.getLegacyClassification());
    }

    @Test
    public void testCanaraBankIsImportant() {
        ClassificationResult result = classifier.classifyThread("CANBNK", "Rs 5000.00 debited from A/C XX1234", false);
        assertEquals(SmsCategory.BANKING, result.getCategory());
        assertTrue("Canara Bank must remain IMPORTANT", result.isImportant());
        assertEquals(Message.CLASSIFICATION_IMPORTANT, result.getLegacyClassification());
    }

    @Test
    public void testAmazonShoppingIsBin() {
        ClassificationResult result = classifier.classifyThread("AMAZON", "Your Amazon order has been dispatched", false);
        assertEquals(SmsCategory.SHOPPING, result.getCategory());
        assertFalse("Amazon must remain BIN", result.isImportant());
        assertEquals(Message.CLASSIFICATION_BIN, result.getLegacyClassification());
    }

    @Test
    public void testGoogleOtpCategory() {
        ClassificationResult result = classifier.classifyThread("GOOGLE", "Your Google verification code is 482910", false);
        assertEquals(SmsCategory.OTP, result.getCategory());
        assertTrue("New Google OTP must start as IMPORTANT", result.isImportant());
    }

    @Test
    public void testCategoryTieBreakingPriority() {
        // BANKING (priority 2) vs TELECOM (priority 7) when scores are equal -> BANKING wins
        ClassificationResult bankRes = classifier.classifyThread("HDFCBK", "Airtel recharge bill paid", false);
        assertEquals(SmsCategory.BANKING, bankRes.getCategory());

        // OTP (priority 1) vs BANKING (priority 2) -> OTP wins
        ClassificationResult otpRes = classifier.classifyThread("HDFCBK", "Your HDFC Bank OTP code is 992812", false);
        assertEquals(SmsCategory.OTP, otpRes.getCategory());
    }
}
