package com.example.uniquemessage;

import com.example.uniquemessage.data.classification.ClassificationResult;
import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import com.example.uniquemessage.data.classification.SmsCategory;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class HybridConversationClassifierTest {

    private HybridConversationClassifier classifier;

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
        classifier = new HybridConversationClassifier();
    }

    @Test
    public void testBankThreadClassification() {
        ClassificationResult result = classifier.classifyThread(
                "VM-HDFCBK",
                "Rs. 4500 credited to A/C XX8901 via UPI Txn ID 3490123. Account Balance: Rs 56,000",
                false
        );

        assertEquals(SmsCategory.BANKING, result.getCategory());
        assertTrue(result.isImportant());
        assertTrue(result.getConfidenceScore() >= 80);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, result.getLegacyClassification());
        assertTrue(result.getExplanation().contains("Category: Banking"));
        assertTrue(result.getExplanation().contains("Important: true"));
        assertTrue(result.getExplanation().contains("Sender matched HDFC Bank"));
    }

    @Test
    public void testOtpThreadClassification() {
        ClassificationResult result = classifier.classifyThread(
                "AX-GOOGLE",
                "Your Google verification code is 849201. Do not share this OTP with anyone.",
                false
        );

        assertEquals(SmsCategory.OTP, result.getCategory());
        assertTrue(result.isImportant());
        assertTrue(result.getConfidenceScore() >= 80);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, result.getLegacyClassification());
        assertTrue(result.getExplanation().toLowerCase().contains("otp verification code detected"));
    }

    @Test
    public void testPromotionsClassification() {
        ClassificationResult result = classifier.classifyThread(
                "MYNTRA",
                "50% OFF! Claim your reward now on limited time offer. Flat 70% off discount!",
                false
        );

        assertEquals(SmsCategory.PROMOTIONS, result.getCategory());
        assertFalse(result.isImportant());
        assertTrue(result.getConfidenceScore() >= 80);
        assertEquals(Message.CLASSIFICATION_BIN, result.getLegacyClassification());
        assertTrue(result.getExplanation().contains("Important: false"));
    }

    @Test
    public void testSpamLotteryClassification() {
        ClassificationResult result = classifier.classifyThread(
                "WINNER",
                "Congratulations! You won jackpot prize lottery of Rs 1,00,000 in lucky draw casino!",
                false
        );

        assertEquals(SmsCategory.SPAM, result.getCategory());
        assertFalse(result.isImportant());
        assertTrue(result.getConfidenceScore() >= 80);
        assertEquals(Message.CLASSIFICATION_BIN, result.getLegacyClassification());
    }

    @Test
    public void testGovernmentScholarshipClassification() {
        ClassificationResult result = classifier.classifyThread(
                "JD-UIDAI",
                "Government scheme scholarship subsidy of Rs 2500 credited for your Aadhaar verification.",
                false
        );

        assertEquals(SmsCategory.GOVERNMENT, result.getCategory());
        assertTrue(result.isImportant());
        assertTrue(result.getConfidenceScore() >= 80);
    }

    @Test
    public void testDeliveryArrivingTodayClassification() {
        ClassificationResult result = classifier.classifyThread(
                "AMAZON",
                "Your package is out for delivery today with BlueDart courier. Tracking ID: AWB9840123.",
                false
        );

        assertEquals(SmsCategory.DELIVERY, result.getCategory());
        assertFalse(result.isImportant());
        assertTrue(result.getConfidenceScore() >= 80);
    }

    @Test
    public void testHealthcareAppointmentClassification() {
        ClassificationResult result = classifier.classifyThread(
                "APOLLO",
                "Your doctor appointment at Apollo Clinic is confirmed. Blood test lab report available.",
                false
        );

        assertEquals(SmsCategory.HEALTHCARE, result.getCategory());
        assertTrue(result.isImportant());
        assertTrue(result.getConfidenceScore() >= 80);
    }

    @Test
    public void testBillsUtilitiesClassification() {
        ClassificationResult result = classifier.classifyThread(
                "JD-TNEB",
                "Electricity bill statement due date is 30-Jul-2026. Pay Rs 1450 to avoid disconnection.",
                false
        );

        assertEquals(SmsCategory.BILLS_UTILITIES, result.getCategory());
        assertTrue(result.isImportant());
        assertTrue(result.getConfidenceScore() >= 80);
    }

    @Test
    public void testPersonalContactClassification() {
        ClassificationResult result = classifier.classifyThread(
                "+919876543210",
                "Hey bro, where are you? Call me when home.",
                true
        );

        assertEquals(SmsCategory.PERSONAL, result.getCategory());
        assertTrue(result.isImportant());
        assertTrue(result.getConfidenceScore() >= 60);
    }

    @Test
    public void testThreadUpdatingHysteresis() {
        ClassificationResult initial = classifier.classifyThread(
                "VM-HDFCBK",
                "Rs. 500 debited from account A/C XX1234",
                false
        );
        assertEquals(SmsCategory.BANKING, initial.getCategory());

        List<String> threadMessages = Arrays.asList(
                "Rs. 500 debited from account A/C XX1234",
                "Thank you for contacting customer support."
        );

        ClassificationResult reevaluated = classifier.reevaluateThreadCategory(
                initial.getCategory().getDisplayName(),
                initial.isImportant(),
                initial.getConfidenceScore(),
                "VM-HDFCBK",
                threadMessages,
                false
        );

        assertEquals(SmsCategory.BANKING, reevaluated.getCategory());
        assertTrue(reevaluated.isImportant());
    }

    @Test
    public void testExplainabilityFormatting() {
        ClassificationResult result = classifier.classifyThread(
                "VM-HDFCBK",
                "Rs. 1000 credited to account A/C XX1122",
                false
        );

        String explanation = result.getExplanation();
        assertNotNull(explanation);
        assertTrue(explanation.contains("Category: Banking"));
        assertTrue(explanation.contains("Important: true"));
        assertTrue(explanation.contains("Confidence:"));
        assertTrue(explanation.contains("Reason:"));
        assertTrue(explanation.contains("✓"));
    }
}
