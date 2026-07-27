package com.example.uniquemessage.data.classification;

import com.example.uniquemessage.Message;

public enum SmsCategory {
    PERSONAL("Personal"),
    OTP("OTP"),
    BANKING("Banking"),
    GOVERNMENT("Government"),
    EDUCATION("Education"),
    SHOPPING("Shopping"),
    DELIVERY("Delivery"),
    HEALTHCARE("Healthcare"),
    TELECOM("Telecom"),
    BILLS_UTILITIES("Bills & Utilities"),
    TRAVEL("Travel"),
    WORK("Work"),
    PROMOTIONS("Promotions"),
    SPAM("Spam"),
    GENERAL("General");

    private final String displayName;

    SmsCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Map category and isImportant flag to Askit legacy UI classification (IMPORTANT vs BIN).
     */
    public String getLegacyClassification(boolean isImportant) {
        return isImportant ? Message.CLASSIFICATION_IMPORTANT : Message.CLASSIFICATION_BIN;
    }

    public String getLegacyClassification() {
        switch (this) {
            case PROMOTIONS:
            case SPAM:
                return Message.CLASSIFICATION_BIN;
            default:
                return Message.CLASSIFICATION_IMPORTANT;
        }
    }

    public static SmsCategory fromDisplayName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return GENERAL;
        }
        String clean = name.trim();
        for (SmsCategory cat : SmsCategory.values()) {
            if (cat.displayName.equalsIgnoreCase(clean) || cat.name().equalsIgnoreCase(clean)) {
                return cat;
            }
        }
        // Normalize partial matches
        String lower = clean.toLowerCase();
        if (lower.contains("bank") || lower.contains("finance")) return BANKING;
        if (lower.contains("gov") || lower.contains("scheme")) return GOVERNMENT;
        if (lower.contains("otp") || lower.contains("verification")) return OTP;
        if (lower.contains("deliv") || lower.contains("courier") || lower.contains("ship")) return DELIVERY;
        if (lower.contains("shop") || lower.contains("e-commerce") || lower.contains("ecommerce")) return SHOPPING;
        if (lower.contains("health") || lower.contains("hospit") || lower.contains("medical")) return HEALTHCARE;
        if (lower.contains("edu") || lower.contains("school") || lower.contains("college")) return EDUCATION;
        if (lower.contains("bill") || lower.contains("util")) return BILLS_UTILITIES;
        if (lower.contains("telecom") || lower.contains("recharge")) return TELECOM;
        if (lower.contains("travel") || lower.contains("flight") || lower.contains("train")) return TRAVEL;
        if (lower.contains("work") || lower.contains("job") || lower.contains("office")) return WORK;
        if (lower.contains("promo") || lower.contains("offer") || lower.contains("discount")) return PROMOTIONS;
        if (lower.contains("spam") || lower.contains("betting") || lower.contains("lottery")) return SPAM;
        if (lower.contains("person")) return PERSONAL;

        return GENERAL;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
