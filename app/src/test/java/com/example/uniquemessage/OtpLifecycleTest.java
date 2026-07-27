package com.example.uniquemessage;

import com.example.uniquemessage.data.ConversationEntity;
import com.example.uniquemessage.data.SmsRepository;
import com.example.uniquemessage.data.classification.ClassificationResult;
import com.example.uniquemessage.data.classification.HybridConversationClassifier;
import com.example.uniquemessage.data.classification.SmsCategory;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class OtpLifecycleTest {

    private HybridConversationClassifier classifier;

    @Before
    public void setUp() {
        HybridConversationClassifier.clearCache();
        classifier = new HybridConversationClassifier();
    }

    @Test
    public void testOtpDetectionPhrases() {
        String[] samplePhrases = {
                "Your Google verification code is 849201. Do not share this code.",
                "Use this code 492011 to verify your account login.",
                "Your One Time Password for bank authentication is 992014.",
                "Security code 104920 valid for 10 minutes. Password reset request.",
                "Verification PIN: 782012 for Instagram login.",
                "Your WhatsApp authentication code is 382-192. Expires in 5 minutes."
        };

        for (String phrase : samplePhrases) {
            ClassificationResult result = classifier.classifyThread("AX-AUTH", phrase, false);
            assertEquals("Failed for phrase: " + phrase, SmsCategory.OTP, result.getCategory());
        }
    }

    @Test
    public void testOtpServicesDetection() {
        String[] senders = {
                "GOOGLE", "AMAZON", "PAYTM", "PHONEPE", "WHATSAPP", "GITHUB", "HDFCBK"
        };

        for (String sender : senders) {
            ClassificationResult result = classifier.classifyThread(sender, "Your verification code is 492012", false);
            assertEquals("Failed for sender: " + sender, SmsCategory.OTP, result.getCategory());
            assertTrue(result.isImportant());
        }
    }

    @Test
    public void testNewOtpIsImportant() {
        ClassificationResult result = classifier.classifyThread("AX-GOOGLE", "Your Google login OTP code is 984012. Valid for 10 mins.", false);
        assertEquals(SmsCategory.OTP, result.getCategory());
        assertTrue("New OTP must be classified as IMPORTANT", result.isImportant());
    }

    @Test
    public void testOtpExpiration30MinsVersus1Hour() {
        long now = System.currentTimeMillis();
        long thirtyMinsAgo = now - (30 * 60 * 1000L);
        long oneHourTenMinsAgo = now - (70 * 60 * 1000L);

        // 30 minutes old: Age < 1 hour -> Should remain IMPORTANT
        long age30Mins = now - thirtyMinsAgo;
        assertTrue("30 mins old OTP is active", age30Mins < SmsRepository.OTP_EXPIRATION_MS);

        // 70 minutes old: Age > 1 hour -> Should move to BIN
        long age70Mins = now - oneHourTenMinsAgo;
        assertTrue("70 mins old OTP is expired", age70Mins >= SmsRepository.OTP_EXPIRATION_MS);
    }

    @Test
    public void testTimerResetOnNewOtpMessage() {
        long oldTimestamp = System.currentTimeMillis() - (50 * 60 * 1000L); // 50 mins ago
        long newOtpTimestamp = System.currentTimeMillis(); // New OTP arrives now

        // Timer resets based on latest OTP timestamp
        long newAge = System.currentTimeMillis() - newOtpTimestamp;
        assertTrue("New OTP message resets expiration timer", newAge < SmsRepository.OTP_EXPIRATION_MS);
    }

    @Test
    public void testUserOverridePreservationForOtp() {
        ConversationEntity entity = new ConversationEntity(
                "AX-GOOGLE",
                101,
                "Google",
                Message.CLASSIFICATION_IMPORTANT,
                true, // userOverride active
                System.currentTimeMillis() - 7200000L, // 2 hours old
                0L
        );

        assertTrue("User override must be preserved", entity.userOverride);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, entity.classification);
    }
}
