package com.example.uniquemessage.data;

import android.content.Context;
import android.content.SharedPreferences;

public class BinSettingsManager {

    private static final String PREF_NAME = "bin_settings_pref";
    private static final String KEY_AUTO_DELETE_DAYS = "auto_delete_days";
    
    public static final int DEFAULT_AUTO_DELETE_DAYS = 5;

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

    private final SharedPreferences prefs;

    public BinSettingsManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public int getAutoDeleteDays() {
        return prefs.getInt(KEY_AUTO_DELETE_DAYS, DEFAULT_AUTO_DELETE_DAYS);
    }

    public void setAutoDeleteDays(int days) {
        prefs.edit().putInt(KEY_AUTO_DELETE_DAYS, days).apply();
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
}
