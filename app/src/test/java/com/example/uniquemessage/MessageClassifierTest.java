package com.example.uniquemessage;

import com.example.uniquemessage.data.MessageClassifier;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MessageClassifierTest {

    @Test
    public void testOtpClassification() {
        Message msg = new Message(Message.TYPE_INCOMING, "Your OTP is 482910 for login. Do not share with anyone.", "10:00", "AD-BANK", 0);
        msg.address = "AD-BANK";

        MessageClassifier.classify(msg);

        assertTrue(msg.isOtp);
        assertEquals(Message.CLASSIFICATION_BIN, msg.classification);
        assertTrue(msg.movedToBinTime > 0);
    }

    @Test
    public void testBankingClassification() {
        Message msg = new Message(Message.TYPE_INCOMING, "Rs. 500.00 debited from acct XX1234 on 26-Jul-26 via UPI/GPay. Avail Bal Rs 15200.", "10:05", "HDFCBK", 0);
        msg.address = "HDFCBK";

        MessageClassifier.classify(msg);

        assertFalse(msg.isOtp);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, msg.classification);
        assertEquals(0L, msg.movedToBinTime);
    }

    @Test
    public void testSpamClassification() {
        Message msg = new Message(Message.TYPE_INCOMING, "Special Offer! Get 50% off on your next shopping order. Click here to claim bonus cash now!", "11:00", "AD-PROMO", 0);
        msg.address = "AD-PROMO";

        MessageClassifier.classify(msg);

        assertFalse(msg.isOtp);
        assertEquals(Message.CLASSIFICATION_BIN, msg.classification);
        assertTrue(msg.movedToBinTime > 0);
    }

    @Test
    public void testPersonalClassification() {
        Message msg = new Message(Message.TYPE_INCOMING, "Hey, are we still meeting for lunch today?", "12:00", "+919876543210", 0);
        msg.address = "+919876543210";

        MessageClassifier.classify(msg);

        assertFalse(msg.isOtp);
        assertEquals(Message.CLASSIFICATION_IMPORTANT, msg.classification);
        assertEquals(0L, msg.movedToBinTime);
    }
}
