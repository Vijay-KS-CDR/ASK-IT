package com.example.uniquemessage;

import com.example.uniquemessage.ai.PrivacyFilter;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PrivacyFilterTest {

    @Test
    public void testBankSmsSanitizing() {
        String original = "HDFC Bank:\nA/C XX45891234 has been debited by ₹1250.\nAvailable Balance ₹8200.\nTxn ID 3456789123.\nUPI ID vijay@oksbi";
        String sanitized = PrivacyFilter.sanitizeForAI(original);

        assertTrue(sanitized.contains("HDFC Bank"));
        assertTrue(sanitized.contains("₹1250"));
        assertTrue(sanitized.contains("₹8200"));
        assertTrue(sanitized.contains("[ACCOUNT_NUMBER]"));
        assertTrue(sanitized.contains("[REFERENCE_ID]"));
        assertTrue(sanitized.contains("[UPI_ID]"));

        assertFalse(sanitized.contains("XX45891234"));
        assertFalse(sanitized.contains("3456789123"));
        assertFalse(sanitized.contains("vijay@oksbi"));
    }

    @Test
    public void testOtpPreservation() {
        String original = "Your OTP for transaction at SBI is 482913. Do not share it.";
        String sanitized = PrivacyFilter.sanitizeForAI(original);

        assertTrue(sanitized.contains("482913"));
        assertTrue(sanitized.contains("SBI"));
    }

    @Test
    public void testCardAndIdentifiersSanitizing() {
        String input = "Card XXXX XXXX XXXX 4589 used. PAN ABCDE1234F IFSC SBIN0001234 Cust ID 889900 CRN 123456 Loan No 556677 Policy No 998877 AWB 11223344 Email test@example.com";
        String sanitized = PrivacyFilter.sanitizeForAI(input);

        assertTrue(sanitized.contains("[CARD_NUMBER]"));
        assertTrue(sanitized.contains("[PAN]"));
        assertTrue(sanitized.contains("[IFSC]"));
        assertTrue(sanitized.contains("[CUSTOMER_ID]"));
        assertTrue(sanitized.contains("[CRN]"));
        assertTrue(sanitized.contains("[LOAN_ACCOUNT]"));
        assertTrue(sanitized.contains("[POLICY_NUMBER]"));
        assertTrue(sanitized.contains("[TRACKING_ID]"));
        assertTrue(sanitized.contains("[EMAIL]"));

        assertFalse(sanitized.contains("ABCDE1234F"));
        assertFalse(sanitized.contains("SBIN0001234"));
        assertFalse(sanitized.contains("test@example.com"));
    }

    @Test
    public void testPhoneNumberSanitizing() {
        String input = "Call support at +919876543210 for assistance with order Amazon.";
        String sanitized = PrivacyFilter.sanitizeForAI(input);

        assertTrue(sanitized.contains("[PHONE_NUMBER]"));
        assertTrue(sanitized.contains("Amazon"));
        assertFalse(sanitized.contains("9876543210"));
    }
}
