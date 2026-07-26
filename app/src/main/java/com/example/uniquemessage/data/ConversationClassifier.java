package com.example.uniquemessage.data;

import android.util.Log;

import com.example.uniquemessage.Message;

import java.util.Locale;

/**
 * Priority-Based Conversation Classifier for Askit Android App.
 *
 * PRIORITY ORDER:
 * 1. User Override (Handled by caller / repository - never re-classify user-overridden threads).
 * 2. Trusted Organizations (ALWAYS IMPORTANT - Overrides all promotional rules).
 *    - Banks & Financial Institutions
 *    - Government Agencies
 *    - Delivery Services
 *    - Healthcare Providers
 *    - Educational Institutions
 *    - Authentication & Security Services
 *    - Personal Contacts & Unknown Mobile Numbers (IMPORTANT by default)
 * 3. Promotional & Marketing Rules (BIN) - Only evaluated if Priority 2 checks fail.
 */
public class ConversationClassifier {

    private static final String TAG = "ConversationClassifier";

    public static String classifyConversation(String address, String sampleBody, boolean isContact) {
        if (address == null) address = "";
        if (sampleBody == null) sampleBody = "";

        String rawAddress = address.trim();
        String normalizedAddress = stripSenderPrefix(rawAddress).toLowerCase(Locale.ROOT);
        String lowerBody = sampleBody.toLowerCase(Locale.ROOT);

        // Priority 2A: Saved Contact -> Always IMPORTANT
        if (isContact) {
            logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_IMPORTANT, "Saved Android Contact");
            return Message.CLASSIFICATION_IMPORTANT;
        }

        // Priority 2B: Trusted Bank Sender / Content -> Always IMPORTANT
        if (isTrustedBank(normalizedAddress, lowerBody)) {
            logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_IMPORTANT, "Trusted Bank Sender/Content");
            return Message.CLASSIFICATION_IMPORTANT;
        }

        // Priority 2C: Trusted Government Sender / Content -> Always IMPORTANT
        if (isTrustedGovernment(normalizedAddress, lowerBody)) {
            logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_IMPORTANT, "Trusted Government Sender/Content");
            return Message.CLASSIFICATION_IMPORTANT;
        }

        // Priority 2D: Trusted Delivery Sender / Content -> Always IMPORTANT
        if (isTrustedDelivery(normalizedAddress, lowerBody)) {
            logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_IMPORTANT, "Trusted Delivery Sender/Content");
            return Message.CLASSIFICATION_IMPORTANT;
        }

        // Priority 2E: Trusted Healthcare Sender / Content -> Always IMPORTANT
        if (isTrustedHealthcare(normalizedAddress, lowerBody)) {
            logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_IMPORTANT, "Trusted Healthcare Sender/Content");
            return Message.CLASSIFICATION_IMPORTANT;
        }

        // Priority 2F: Trusted Education Sender / Content -> Always IMPORTANT
        if (isTrustedEducation(normalizedAddress, lowerBody)) {
            logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_IMPORTANT, "Trusted Education Sender/Content");
            return Message.CLASSIFICATION_IMPORTANT;
        }

        // Priority 2G: Trusted Authentication / Security -> Always IMPORTANT
        if (isTrustedAuthentication(normalizedAddress, lowerBody)) {
            logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_IMPORTANT, "Trusted Auth/Security Sender/Content");
            return Message.CLASSIFICATION_IMPORTANT;
        }

        // Priority 2H: Personal Mobile Number -> IMPORTANT by default
        if (isPersonalMobileNumber(rawAddress)) {
            logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_IMPORTANT, "Personal Mobile Number");
            return Message.CLASSIFICATION_IMPORTANT;
        }

        // Priority 3: Promotional & Marketing Rules -> BIN
        if (matchesBinRules(normalizedAddress, lowerBody)) {
            logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_BIN, "Matched Promotional/Marketing Rules");
            return Message.CLASSIFICATION_BIN;
        }

        // Default fallback for unrecognized commercial senders -> BIN
        logClassification(rawAddress, normalizedAddress, Message.CLASSIFICATION_BIN, "Unrecognized Commercial Sender");
        return Message.CLASSIFICATION_BIN;
    }

    /**
     * Strips telecom 2-letter prefixes (e.g. VM-HDFCBK, VK-CANBNK, AX-SBIINB, JD-TNEB -> HDFCBK, CANBNK, SBIINB, TNEB).
     */
    public static String stripSenderPrefix(String address) {
        if (address == null || address.isEmpty()) return "";
        String clean = address.trim();
        if (clean.matches("(?i)^[a-z]{2}-[a-z0-9]+$")) {
            return clean.substring(3);
        }
        return clean;
    }

    private static boolean isTrustedBank(String normalizedAddress, String lowerBody) {
        String[] bankCodes = {
                "hdfc", "hdfcbk", "hdfcbank",
                "sbi", "sbiinb",
                "icici", "icicib", "icicibank",
                "axis", "axisbk",
                "canara", "canbnk", "canarabank",
                "iob", "indianbank", "indian bank",
                "pnb", "bob", "bank of baroda", "bankofbaroda",
                "unionbank", "union bank",
                "uco", "ucobank",
                "federal", "idfc", "idfcbank",
                "yesbank", "yes bank", "yesbk",
                "kotak", "indusind",
                "hsbc", "citi", "citibk",
                "bank of india", "bankofindia", "boind",
                "bank of maharashtra", "mahabank",
                "karnataka bank", "karnatakabank", "ktkbnk",
                "kvb", "karur vysya",
                "south indian bank", "sib",
                "rbl", "rblbank",
                "dbs", "dbsbank",
                "standard chartered", "stancat"
        };

        for (String code : bankCodes) {
            if (normalizedAddress.contains(code) || lowerBody.contains(code)) {
                return true;
            }
        }

        String[] bankKeywords = {
                "credited", "debited", "balance", "statement", "transaction",
                "upi", "neft", "rtgs", "imps", "emi", "loan repayment", "account balance"
        };
        for (String kw : bankKeywords) {
            if (lowerBody.contains(kw)) {
                return true;
            }
        }

        return false;
    }

    private static boolean isTrustedGovernment(String normalizedAddress, String lowerBody) {
        String[] govtCodes = {
                "uidai", "digilocker", "passport", "gst", "income tax", "incometax",
                "nsdl", "epfo", "esic", "aadhaar", "election commission", "election",
                "police", "court", "tneb", "eb", "bsnl", "india post", "indiapost",
                "indian railways", "irctc", "railways", "transport department",
                "municipal corporation", "state government", "central government", "gov"
        };

        for (String code : govtCodes) {
            if (normalizedAddress.contains(code) || lowerBody.contains(code)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTrustedDelivery(String normalizedAddress, String lowerBody) {
        String[] deliveryCodes = {
                "amazon", "flipkart", "blue dart", "bluedart", "dtdc", "delhivery",
                "india post", "xpressbees", "ekart", "shadowfax", "swiggy", "zomato",
                "courier", "shipment"
        };

        for (String code : deliveryCodes) {
            if (normalizedAddress.contains(code) || lowerBody.contains(code)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTrustedHealthcare(String normalizedAddress, String lowerBody) {
        String[] healthCodes = {
                "hospital", "clinic", "medical", "lab", "blood test", "appointment", "doctor"
        };

        for (String code : healthCodes) {
            if (normalizedAddress.contains(code) || lowerBody.contains(code)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTrustedEducation(String normalizedAddress, String lowerBody) {
        String[] eduCodes = {
                "school", "college", "university", "exam", "exam board", "hall ticket", "attendance", "fee"
        };

        for (String code : eduCodes) {
            if (normalizedAddress.contains(code) || lowerBody.contains(code)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTrustedAuthentication(String normalizedAddress, String lowerBody) {
        String[] authCodes = {
                "google", "microsoft", "apple", "github", "gitlab", "linkedin",
                "facebook", "instagram", "whatsapp", "telegram", "otp", "verification",
                "security alert", "security alerts"
        };

        for (String code : authCodes) {
            if (normalizedAddress.contains(code) || lowerBody.contains(code)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPersonalMobileNumber(String address) {
        if (address == null || address.isEmpty()) return false;
        String clean = address.replaceAll("[\\s\\-\\(\\)]", "");
        return clean.matches("^\\+?\\d{7,15}$");
    }

    private static boolean matchesBinRules(String normalizedAddress, String lowerBody) {
        // Shopping Promotions
        String[] shoppingPromos = {"myntra", "ajio", "nykaa", "meesho"};
        for (String brand : shoppingPromos) {
            if (normalizedAddress.contains(brand) || lowerBody.contains(brand)) return true;
        }

        // Food Promotions
        String[] foodPromos = {"domino", "pizza hut", "pizzahut", "kfc", "mcdonald"};
        for (String brand : foodPromos) {
            if (normalizedAddress.contains(brand) || lowerBody.contains(brand)) return true;
        }

        // Entertainment Promotions
        String[] entPromos = {"hotstar", "sonyliv", "zee5"};
        for (String brand : entPromos) {
            if (normalizedAddress.contains(brand) || lowerBody.contains(brand)) return true;
        }

        // Marketing Keywords
        String[] marketingKeywords = {
                "discount", "offer", "sale", "cashback", "coupon", "festival offer",
                "buy now", "limited time", "limited time offer", "free gift", "congratulations",
                "apply now", "click here", "claim", "bonus", "hurry", "win cash", "unsubscribed"
        };
        for (String kw : marketingKeywords) {
            if (lowerBody.contains(kw)) return true;
        }

        // Financial Marketing
        String[] finMarketing = {
                "credit card offer", "credit card marketing", "loan offer", "loan marketing",
                "insurance offer", "insurance marketing", "investment promotion", "investment marketing",
                "instant loan", "pre-approved loan", "zero annual fee"
        };
        for (String kw : finMarketing) {
            if (lowerBody.contains(kw)) return true;
        }

        // Spam
        String[] spamKeywords = {
                "lottery", "prize", "lucky draw", "casino", "betting", "crypto promotion",
                "crypto", "poker", "rummy", "dream11", "mpl", "jackpot"
        };
        for (String kw : spamKeywords) {
            if (lowerBody.contains(kw)) return true;
        }

        return false;
    }

    private static void logClassification(String rawAddress, String normalizedAddress, String result, String reason) {
        try {
            Log.d(TAG, "Address: '" + rawAddress + "' | Normalized: '" + normalizedAddress + "' | Classification: " + result + " | Reason: " + reason);
        } catch (Throwable t) {
            // Safe fallback for non-Android unit test environment
        }
    }
}
