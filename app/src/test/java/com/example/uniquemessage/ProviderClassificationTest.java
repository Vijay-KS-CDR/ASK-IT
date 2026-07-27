package com.example.uniquemessage;

import com.example.uniquemessage.ai.PrivacyFilter;
import com.example.uniquemessage.data.classification.ClassificationResult;
import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import com.example.uniquemessage.data.classification.SmsCategory;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProviderClassificationTest {

    private HybridConversationClassifier classifier;

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
        classifier = new HybridConversationClassifier();
    }

    @Test
    public void testImportantProviders() {
        String[] importantSenders = {
                "VM-CANBNK", "AX-SBIINB", "AD-ICICIB", "VK-HDFCBK", "AX-UIDAI", "VM-ITDEPT", "VK-GOOGLE", "AX-IRCTC"
        };

        for (String sender : importantSenders) {
            ClassificationResult result = classifier.classifyThread(sender, "Important notification update", false);
            assertTrue("Expected IMPORTANT for sender: " + sender, result.isImportant());
        }
    }

    @Test
    public void testBinProviders() {
        String[] binSenders = {
                "VM-AIRTEL", "VK-JIO", "AX-BSNL", "AD-AMAZON", "VK-FKRT", "AX-SWIGGY", "VM-ZOMATO"
        };

        for (String sender : binSenders) {
            ClassificationResult result = classifier.classifyThread(sender, "Check out our latest update", false);
            assertFalse("Expected BIN for sender: " + sender, result.isImportant());
        }
    }

    @Test
    public void testPrivacyMaskingBeforeAi() {
        String rawSms = "A/c 123456 debited Rs. 5,000 for UPI 9876543210@oksbi. OTP 492012. Link: https://secure.bank.com";
        String masked = PrivacyFilter.sanitizeForAI(rawSms);

        assertFalse(masked.contains("123456"));
        assertFalse(masked.contains("9876543210@oksbi"));
        assertFalse(masked.contains("https://secure.bank.com"));
        assertTrue(masked.contains("[ACCOUNT_NUMBER]"));
        assertTrue(masked.contains("[UPI_ID]"));
        assertTrue(masked.contains("[LINK]"));
    }
}
