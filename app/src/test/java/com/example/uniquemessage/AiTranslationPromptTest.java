package com.example.uniquemessage;

import com.example.uniquemessage.ai.PrivacyFilter;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AiTranslationPromptTest {

    @Test
    public void testDescriptiveWordsPreservationInPrivacyFilter() {
        String input = "HDFC Bank: Your A/C XX4589 has been credited by Rs 1250. UPI ID test@oksbi. OTP is 482913. Ref ID 12345678.";
        String sanitized = PrivacyFilter.sanitizeForAI(input);

        // Verify descriptive keywords and provider names remain intact
        assertTrue(sanitized.contains("HDFC Bank"));
        assertTrue(sanitized.contains("credited"));
        assertTrue(sanitized.contains("OTP"));

        // Verify sensitive values are masked
        assertFalse(sanitized.contains("XX4589"));
        assertFalse(sanitized.contains("test@oksbi"));
        assertFalse(sanitized.contains("12345678"));
        assertTrue(sanitized.contains("[ACCOUNT_NUMBER]"));
        assertTrue(sanitized.contains("[UPI_ID]"));
        assertTrue(sanitized.contains("[REFERENCE_ID]"));
    }
}
