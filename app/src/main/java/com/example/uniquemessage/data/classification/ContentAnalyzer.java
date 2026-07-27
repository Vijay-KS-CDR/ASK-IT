package com.example.uniquemessage.data.classification;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ContentAnalyzer {

    public static class CategoryScore {
        public int score = 0;
        public final List<String> matchedKeywords = new ArrayList<>();
    }

    private static class KeywordRule {
        final String keyword;
        final int weight;

        KeywordRule(String keyword, int weight) {
            this.keyword = keyword.toLowerCase(Locale.ROOT);
            this.weight = weight;
        }
    }

    private final Map<SmsCategory, List<KeywordRule>> categoryRules = new EnumMap<>(SmsCategory.class);

    public ContentAnalyzer() {
        initRules();
    }

    private void initRules() {
        // OTP Keywords
        addRule(SmsCategory.OTP, "otp", 100);
        addRule(SmsCategory.OTP, "one time password", 100);
        addRule(SmsCategory.OTP, "verification code", 100);
        addRule(SmsCategory.OTP, "verification pin", 100);
        addRule(SmsCategory.OTP, "verification", 80);
        addRule(SmsCategory.OTP, "authentication code", 100);
        addRule(SmsCategory.OTP, "auth code", 100);
        addRule(SmsCategory.OTP, "security code", 100);
        addRule(SmsCategory.OTP, "login code", 100);
        addRule(SmsCategory.OTP, "reset code", 100);
        addRule(SmsCategory.OTP, "password reset", 100);
        addRule(SmsCategory.OTP, "use this code", 100);
        addRule(SmsCategory.OTP, "do not share this code", 100);
        addRule(SmsCategory.OTP, "valid for", 50);
        addRule(SmsCategory.OTP, "expires in", 50);
        addRule(SmsCategory.OTP, "passcode", 80);
        addRule(SmsCategory.OTP, "secret code", 80);
        addRule(SmsCategory.OTP, "confirm code", 80);
        addRule(SmsCategory.OTP, "confirmation code", 80);

        // Banking Keywords
        addRule(SmsCategory.BANKING, "credited", 20);
        addRule(SmsCategory.BANKING, "debited", 20);
        addRule(SmsCategory.BANKING, "balance", 15);
        addRule(SmsCategory.BANKING, "account", 10);
        addRule(SmsCategory.BANKING, "a/c", 10);
        addRule(SmsCategory.BANKING, "upi", 15);
        addRule(SmsCategory.BANKING, "neft", 15);
        addRule(SmsCategory.BANKING, "rtgs", 15);
        addRule(SmsCategory.BANKING, "imps", 15);
        addRule(SmsCategory.BANKING, "transaction", 15);
        addRule(SmsCategory.BANKING, "statement", 10);
        addRule(SmsCategory.BANKING, "loan repayment", 15);
        addRule(SmsCategory.BANKING, "emi", 15);
        addRule(SmsCategory.BANKING, "atm", 10);

        // Government & Schemes & Scholarship Keywords
        addRule(SmsCategory.GOVERNMENT, "government", 20);
        addRule(SmsCategory.GOVERNMENT, "govt", 20);
        addRule(SmsCategory.GOVERNMENT, "scholarship", 25);
        addRule(SmsCategory.GOVERNMENT, "government scheme", 25);
        addRule(SmsCategory.GOVERNMENT, "yojana", 25);
        addRule(SmsCategory.GOVERNMENT, "subsidy", 20);
        addRule(SmsCategory.GOVERNMENT, "pension", 20);
        addRule(SmsCategory.GOVERNMENT, "aadhaar", 20);
        addRule(SmsCategory.GOVERNMENT, "uidai", 20);
        addRule(SmsCategory.GOVERNMENT, "digilocker", 25);
        addRule(SmsCategory.GOVERNMENT, "diglkr", 20);
        addRule(SmsCategory.GOVERNMENT, "security alert", 20);
        addRule(SmsCategory.GOVERNMENT, "income tax", 20);
        addRule(SmsCategory.GOVERNMENT, "challan", 20);
        addRule(SmsCategory.GOVERNMENT, "epfo", 20);
        addRule(SmsCategory.GOVERNMENT, "voter id", 20);
        addRule(SmsCategory.GOVERNMENT, "passport", 20);

        // Education Keywords
        addRule(SmsCategory.EDUCATION, "school", 15);
        addRule(SmsCategory.EDUCATION, "college", 15);
        addRule(SmsCategory.EDUCATION, "university", 15);
        addRule(SmsCategory.EDUCATION, "exam", 15);
        addRule(SmsCategory.EDUCATION, "hall ticket", 20);
        addRule(SmsCategory.EDUCATION, "attendance", 20);
        addRule(SmsCategory.EDUCATION, "tuition fee", 20);
        addRule(SmsCategory.EDUCATION, "exam result", 20);
        addRule(SmsCategory.EDUCATION, "class schedule", 15);

        // Shopping Keywords
        addRule(SmsCategory.SHOPPING, "order placed", 20);
        addRule(SmsCategory.SHOPPING, "order confirmed", 20);
        addRule(SmsCategory.SHOPPING, "purchase", 15);
        addRule(SmsCategory.SHOPPING, "invoice", 15);
        addRule(SmsCategory.SHOPPING, "cart", 10);
        addRule(SmsCategory.SHOPPING, "myntra", 15);
        addRule(SmsCategory.SHOPPING, "ajio", 15);

        // Delivery Keywords
        addRule(SmsCategory.DELIVERY, "out for delivery", 25);
        addRule(SmsCategory.DELIVERY, "shipped", 20);
        addRule(SmsCategory.DELIVERY, "dispatched", 20);
        addRule(SmsCategory.DELIVERY, "courier", 15);
        addRule(SmsCategory.DELIVERY, "shipment", 15);
        addRule(SmsCategory.DELIVERY, "tracking", 15);
        addRule(SmsCategory.DELIVERY, "package", 15);
        addRule(SmsCategory.DELIVERY, "arriving today", 20);
        addRule(SmsCategory.DELIVERY, "bluedart", 15);
        addRule(SmsCategory.DELIVERY, "dtdc", 15);

        // Healthcare & Appointments Keywords
        addRule(SmsCategory.HEALTHCARE, "appointment", 20);
        addRule(SmsCategory.HEALTHCARE, "doctor", 15);
        addRule(SmsCategory.HEALTHCARE, "hospital", 15);
        addRule(SmsCategory.HEALTHCARE, "clinic", 15);
        addRule(SmsCategory.HEALTHCARE, "lab report", 20);
        addRule(SmsCategory.HEALTHCARE, "blood test", 20);
        addRule(SmsCategory.HEALTHCARE, "prescription", 20);
        addRule(SmsCategory.HEALTHCARE, "patient", 15);

        // Telecom & Recharge Keywords
        addRule(SmsCategory.TELECOM, "recharge", 20);
        addRule(SmsCategory.TELECOM, "top-up", 20);
        addRule(SmsCategory.TELECOM, "validity", 15);
        addRule(SmsCategory.TELECOM, "data pack", 15);
        addRule(SmsCategory.TELECOM, "plan expired", 20);
        addRule(SmsCategory.TELECOM, "prepaid", 15);
        addRule(SmsCategory.TELECOM, "postpaid", 15);

        // Bills & Utilities Keywords
        addRule(SmsCategory.BILLS_UTILITIES, "bill", 20);
        addRule(SmsCategory.BILLS_UTILITIES, "electricity", 20);
        addRule(SmsCategory.BILLS_UTILITIES, "utility", 20);
        addRule(SmsCategory.BILLS_UTILITIES, "electricity bill", 25);
        addRule(SmsCategory.BILLS_UTILITIES, "eb bill", 25);
        addRule(SmsCategory.BILLS_UTILITIES, "water bill", 25);
        addRule(SmsCategory.BILLS_UTILITIES, "gas bill", 25);
        addRule(SmsCategory.BILLS_UTILITIES, "due date", 20);
        addRule(SmsCategory.BILLS_UTILITIES, "bill payment", 20);
        addRule(SmsCategory.BILLS_UTILITIES, "broadband bill", 20);
        addRule(SmsCategory.BILLS_UTILITIES, "wifi bill", 20);

        // Travel Keywords
        addRule(SmsCategory.TRAVEL, "pnr", 25);
        addRule(SmsCategory.TRAVEL, "flight", 20);
        addRule(SmsCategory.TRAVEL, "train", 20);
        addRule(SmsCategory.TRAVEL, "boarding", 20);
        addRule(SmsCategory.TRAVEL, "ticket confirmed", 20);
        addRule(SmsCategory.TRAVEL, "hotel booking", 20);
        addRule(SmsCategory.TRAVEL, "irctc", 20);

        // Work Keywords
        addRule(SmsCategory.WORK, "interview", 20);
        addRule(SmsCategory.WORK, "meeting link", 20);
        addRule(SmsCategory.WORK, "salary credited", 25);
        addRule(SmsCategory.WORK, "payslip", 20);
        addRule(SmsCategory.WORK, "office", 10);

        // Personal Keywords
        addRule(SmsCategory.PERSONAL, "hey", 15);
        addRule(SmsCategory.PERSONAL, "call me", 15);
        addRule(SmsCategory.PERSONAL, "see you", 15);
        addRule(SmsCategory.PERSONAL, "where are you", 15);
        addRule(SmsCategory.PERSONAL, "bro", 15);
        addRule(SmsCategory.PERSONAL, "home", 10);
        addRule(SmsCategory.PERSONAL, "thanks", 10);

        // Promotions Keywords
        addRule(SmsCategory.PROMOTIONS, "50% off", 35);
        addRule(SmsCategory.PROMOTIONS, "claim your reward", 35);
        addRule(SmsCategory.PROMOTIONS, "limited time offer", 35);
        addRule(SmsCategory.PROMOTIONS, "discount", 25);
        addRule(SmsCategory.PROMOTIONS, "offer", 25);
        addRule(SmsCategory.PROMOTIONS, "sale", 25);
        addRule(SmsCategory.PROMOTIONS, "% off", 25);
        addRule(SmsCategory.PROMOTIONS, "off", 15);
        addRule(SmsCategory.PROMOTIONS, "cashback", 20);
        addRule(SmsCategory.PROMOTIONS, "coupon", 25);
        addRule(SmsCategory.PROMOTIONS, "promo", 25);
        addRule(SmsCategory.PROMOTIONS, "deal", 20);
        addRule(SmsCategory.PROMOTIONS, "shop now", 25);
        addRule(SmsCategory.PROMOTIONS, "buy now", 25);
        addRule(SmsCategory.PROMOTIONS, "festival", 20);
        addRule(SmsCategory.PROMOTIONS, "buy 1 get 1", 30);
        addRule(SmsCategory.PROMOTIONS, "free gift", 25);
        addRule(SmsCategory.PROMOTIONS, "flat % off", 25);
        addRule(SmsCategory.PROMOTIONS, "limited time", 25);
        addRule(SmsCategory.PROMOTIONS, "claim", 20);
        addRule(SmsCategory.PROMOTIONS, "reward", 20);
        addRule(SmsCategory.PROMOTIONS, "congratulations", 20);
        addRule(SmsCategory.PROMOTIONS, "apply now", 20);
        addRule(SmsCategory.PROMOTIONS, "click here", 20);

        // Spam Keywords
        addRule(SmsCategory.SPAM, "lottery", 35);
        addRule(SmsCategory.SPAM, "jackpot", 35);
        addRule(SmsCategory.SPAM, "lucky winner", 35);
        addRule(SmsCategory.SPAM, "casino", 35);
        addRule(SmsCategory.SPAM, "betting", 35);
        addRule(SmsCategory.SPAM, "crypto promotion", 35);
        addRule(SmsCategory.SPAM, "rummy", 30);
        addRule(SmsCategory.SPAM, "dream11", 30);
        addRule(SmsCategory.SPAM, "win cash", 35);
    }

    private void addRule(SmsCategory category, String keyword, int weight) {
        List<KeywordRule> list = categoryRules.computeIfAbsent(category, k -> new ArrayList<>());
        list.add(new KeywordRule(keyword, weight));
    }

    public Map<SmsCategory, CategoryScore> analyzeText(String text) {
        Map<SmsCategory, CategoryScore> results = new EnumMap<>(SmsCategory.class);
        if (text == null || text.trim().isEmpty()) {
            return results;
        }

        String lowerText = text.toLowerCase(Locale.ROOT);

        for (Map.Entry<SmsCategory, List<KeywordRule>> entry : categoryRules.entrySet()) {
            SmsCategory category = entry.getKey();
            List<KeywordRule> rules = entry.getValue();

            for (KeywordRule rule : rules) {
                if (lowerText.contains(rule.keyword)) {
                    CategoryScore cs = results.computeIfAbsent(category, k -> new CategoryScore());
                    cs.score += rule.weight;
                    cs.matchedKeywords.add(rule.keyword);
                }
            }
        }

        return results;
    }
}
