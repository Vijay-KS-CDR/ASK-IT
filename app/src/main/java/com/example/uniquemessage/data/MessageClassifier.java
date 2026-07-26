package com.example.uniquemessage.data;

import com.example.uniquemessage.Message;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * On-device rule-based logic to classify messages into IMPORTANT or BIN,
 * and detect OTP messages without using AI models.
 */
public class MessageClassifier {

    private static final Pattern OTP_PATTERN = Pattern.compile("(?i)\\b(\\d{4,8})\\b");
    private static final Pattern OTP_KEYWORD_PATTERN = Pattern.compile("(?i)\\b(otp|one\\s*time\\s*pass(word)?|verification\\s*code|security\\s*code|auth\\s*code|login\\s*code|passcode|secret\\s*code|confirm(ation)?\\s*code)\\b");

    /**
     * Classifies a message and updates its classification, isOtp, and movedToBinTime fields.
     */
    public static void classify(Message message) {
        if (message == null) return;

        String body = message.text != null ? message.text : "";
        String address = message.address != null ? message.address : "";

        // Outgoing messages are always Important
        if (message.type == Message.TYPE_OUTGOING) {
            message.classification = Message.CLASSIFICATION_IMPORTANT;
            message.isOtp = false;
            message.movedToBinTime = 0L;
            return;
        }

        // Check for OTP first
        if (isOtpMessage(body)) {
            message.isOtp = true;
            message.classification = Message.CLASSIFICATION_BIN;
            message.movedToBinTime = System.currentTimeMillis();
            return;
        }

        message.isOtp = false;

        // Check if message matches Bin rules (ads, marketing, spam, loans, gambling, real estate)
        if (isBinMessage(address, body)) {
            message.classification = Message.CLASSIFICATION_BIN;
            message.movedToBinTime = System.currentTimeMillis();
            return;
        }

        // Check if message matches Important rules (banking, UPI, govt, delivery, medical, education, bills, security, personal)
        if (isImportantMessage(address, body)) {
            message.classification = Message.CLASSIFICATION_IMPORTANT;
            message.movedToBinTime = 0L;
            return;
        }

        // Default fallback for general personal SMS (e.g. 10 digit standard numbers)
        if (isPersonalSender(address)) {
            message.classification = Message.CLASSIFICATION_IMPORTANT;
            message.movedToBinTime = 0L;
        } else {
            // Unrecognized commercial sender
            message.classification = Message.CLASSIFICATION_BIN;
            message.movedToBinTime = System.currentTimeMillis();
        }
    }

    public static boolean isOtpMessage(String body) {
        if (body == null || body.trim().isEmpty()) return false;

        String lower = body.toLowerCase(Locale.ROOT);

        // Explicit keyword check
        if (OTP_KEYWORD_PATTERN.matcher(body).find()) {
            return true;
        }

        if (lower.contains("is your code") || lower.contains("use code") || lower.contains("verification")
                || lower.contains("one-time") || lower.contains("don't share") || lower.contains("do not share")) {
            if (OTP_PATTERN.matcher(body).find()) {
                return true;
            }
        }

        return false;
    }

    private static boolean isBinMessage(String address, String body) {
        if (body == null) body = "";
        String lower = body.toLowerCase(Locale.ROOT);

        String[] binKeywords = {
                // Ads & Promotions
                "offer", "discount", "sale", "% off", "cashback", "lucky", "subscribe",
                "promo", "deal", "coupon", "shop now", "buy now", "limited time", "free gift",
                "congratulations", "apply now", "click here", "claim", "bonus", "hurry",
                "win cash", "unsubscribed", "opt out", "use code",
                // Loans & Credit Cards
                "loan", "instant loan", "pre-approved", "credit card offer", "zero annual fee",
                "credit limit", "personal loan", "finance offer",
                // Real Estate
                "flat for sale", "plots", "villa", "apartment", "real estate", "bhk", "property",
                // Gambling & Betting
                "casino", "poker", "betting", "rummy", "dream11", "mpl", "jackpot", "play & win"
        };

        for (String kw : binKeywords) {
            if (lower.contains(kw)) {
                return true;
            }
        }

        return false;
    }

    private static boolean isImportantMessage(String address, String body) {
        if (body == null) body = "";
        String lower = body.toLowerCase(Locale.ROOT);

        String[] importantKeywords = {
                // Banking & Financial
                "bank", "credit", "debit", "acct", "account", "balance", "transaction",
                "transferred", "credited", "debited", "atm", "card", "emi", "fd", "rd",
                "neft", "rtgs", "imps",
                // UPI
                "upi", "gpay", "phonepe", "paytm", "bhim", "vpa", "razorpay",
                // Government
                "gov", "govt", "uidai", "aadhaar", "pan", "tax", "challan", "epfo", "pf",
                "voter", "passport", "income tax",
                // Delivery
                "delivery", "courier", "shipment", "shipped", "out for delivery", "dispatched",
                "order", "track", "amazon", "flipkart", "swiggy", "zomato", "bluedart", "dtdc",
                "delhivery", "dhl", "fedex", "post",
                // Medical
                "doctor", "hospital", "clinic", "appointment", "lab", "pathology", "test report",
                "medicine", "pharmacy", "health",
                // College / School
                "college", "school", "university", "exam", "grade", "fee", "result", "class",
                "student", "admission", "hall ticket", "attendance",
                // Bills
                "bill", "electricity", "eb bill", "water", "gas", "recharge", "due date",
                "postpaid", "broadband", "wifi", "dth",
                // Security
                "security", "alert", "login from", "password reset", "attempt", "suspicious", "unauthorized"
        };

        for (String kw : importantKeywords) {
            if (lower.contains(kw)) {
                return true;
            }
        }

        return false;
    }

    private static boolean isPersonalSender(String address) {
        if (address == null || address.isEmpty()) return false;
        // Standard numeric phone number (e.g. +919876543210 or 9876543210)
        String clean = address.replaceAll("[\\s\\-\\(\\)]", "");
        return clean.matches("^\\+?\\d{7,15}$");
    }
}
