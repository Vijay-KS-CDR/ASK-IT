package com.example.uniquemessage;

import com.example.uniquemessage.data.BinSettingsManager;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ConfigurableOtpAutoMoveTest {

    @Test
    public void testOtpAutoMoveOptionsAndDefaults() {
        assertEquals(5, BinSettingsManager.OTP_AUTO_MOVE_OPTIONS[0]);
        assertEquals(10, BinSettingsManager.OTP_AUTO_MOVE_OPTIONS[1]);
        assertEquals(30, BinSettingsManager.OTP_AUTO_MOVE_OPTIONS[2]);
        assertEquals(60, BinSettingsManager.OTP_AUTO_MOVE_OPTIONS[3]);
        assertEquals(120, BinSettingsManager.OTP_AUTO_MOVE_OPTIONS[4]);

        assertEquals("5 Minutes", BinSettingsManager.OTP_AUTO_MOVE_LABELS[0]);
        assertEquals("10 Minutes", BinSettingsManager.OTP_AUTO_MOVE_LABELS[1]);
        assertEquals("30 Minutes", BinSettingsManager.OTP_AUTO_MOVE_LABELS[2]);
        assertEquals("1 Hour", BinSettingsManager.OTP_AUTO_MOVE_LABELS[3]);
        assertEquals("2 Hours", BinSettingsManager.OTP_AUTO_MOVE_LABELS[4]);
    }

    @Test
    public void testOtpOptionIndexMapping() {
        assertEquals(0, BinSettingsManager.getOtpOptionIndex(5));
        assertEquals(1, BinSettingsManager.getOtpOptionIndex(10));
        assertEquals(2, BinSettingsManager.getOtpOptionIndex(30));
        assertEquals(3, BinSettingsManager.getOtpOptionIndex(60));
        assertEquals(4, BinSettingsManager.getOtpOptionIndex(120));
    }

    @Test
    public void testOtpMillisecondCalculations() {
        BinSettingsManager manager = new BinSettingsManager(null);
        // Default is 60 minutes = 3,600,000 ms
        assertEquals(3600000L, manager.getOtpAutoMoveMs());
    }
}
