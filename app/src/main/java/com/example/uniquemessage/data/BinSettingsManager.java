package com.example.uniquemessage.data;

import android.content.Context;
import android.content.SharedPreferences;

public class BinSettingsManager {

    private static final String PREF_NAME = "bin_settings_pref";
    private static final String KEY_AUTO_DELETE_DAYS = "auto_delete_days";
    private static final String KEY_OTP_AUTO_MOVE_MINUTES = "otp_auto_move_minutes";

    public static final int DEFAULT_AUTO_DELETE_DAYS = 5;
    public static final int DEFAULT_OTP_AUTO_MOVE_MINUTES = 60; // 1 Hour

    public static final int[] AUTO_DELETE_OPTIONS = {-1, 1, 3, 5, 7, 15, 30};
    public static final String[] AUTO_DELETE_LABELS = {
            "Never",
            "1 day",
            "3 days",
            "5 days",
            "7 days",
            "15 days",
            "30 days"
    };

    public static final int[] OTP_AUTO_MOVE_OPTIONS = {5, 10, 30, 60, 120};
    public static final String[] OTP_AUTO_MOVE_LABELS = {
            "5 Minutes",
            "10 Minutes",
            "30 Minutes",
            "1 Hour",
            "2 Hours"
    };

    private final SharedPreferences prefs;

    public BinSettingsManager(Context context) {
        this.prefs = context != null ? context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE) : null;
    }

    public int getAutoDeleteDays() {
        return prefs != null ? prefs.getInt(KEY_AUTO_DELETE_DAYS, DEFAULT_AUTO_DELETE_DAYS) : DEFAULT_AUTO_DELETE_DAYS;
    }

    public void setAutoDeleteDays(int days) {
        if (prefs != null) {
            prefs.edit().putInt(KEY_AUTO_DELETE_DAYS, days).apply();
        }
    }

    public String getAutoDeleteDaysLabel() {
        int days = getAutoDeleteDays();
        for (int i = 0; i < AUTO_DELETE_OPTIONS.length; i++) {
            if (AUTO_DELETE_OPTIONS[i] == days) {
                return AUTO_DELETE_LABELS[i];
            }
        }
        return days + " days";
    }

    public static int getOptionIndex(int days) {
        for (int i = 0; i < AUTO_DELETE_OPTIONS.length; i++) {
            if (AUTO_DELETE_OPTIONS[i] == days) {
                return i;
            }
        }
        return 3; // Default to 5 days index
    }

    public int getOtpAutoMoveMinutes() {
        return prefs != null ? prefs.getInt(KEY_OTP_AUTO_MOVE_MINUTES, DEFAULT_OTP_AUTO_MOVE_MINUTES) : DEFAULT_OTP_AUTO_MOVE_MINUTES;
    }

    public long getOtpAutoMoveMs() {
        return getOtpAutoMoveMinutes() * 60 * 1000L;
    }

    public void setOtpAutoMoveMinutes(int minutes) {
        if (prefs != null) {
            prefs.edit().putInt(KEY_OTP_AUTO_MOVE_MINUTES, minutes).apply();
        }
    }

    public String getOtpAutoMoveLabel() {
        int mins = getOtpAutoMoveMinutes();
        for (int i = 0; i < OTP_AUTO_MOVE_OPTIONS.length; i++) {
            if (OTP_AUTO_MOVE_OPTIONS[i] == mins) {
                return OTP_AUTO_MOVE_LABELS[i];
            }
        }
        return mins + " Minutes";
    }

    public static int getOtpOptionIndex(int minutes) {
        for (int i = 0; i < OTP_AUTO_MOVE_OPTIONS.length; i++) {
            if (OTP_AUTO_MOVE_OPTIONS[i] == minutes) {
                return i;
            }
        }
        return 3; // Default to 1 Hour index (60 mins)
    }
}
