package com.example.uniquemessage.data.classification;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public class SenderAnalyzer {

    public static class SenderMatch {
        public final SmsCategory category;
        public final String providerName;
        public final int score;

        public SenderMatch(SmsCategory category, String providerName, int score) {
            this.category = category;
            this.providerName = providerName;
            this.score = score;
        }
    }

    private static final Map<String, SmsCategory> KNOWN_EXACT_SENDERS = new HashMap<>();
    private static final Pattern TELECOM_PREFIX_PATTERN = Pattern.compile("(?i)^[a-z]{2}-[a-z0-9]+$");
    private static final Pattern PERSONAL_PHONE_PATTERN = Pattern.compile("^\\+?\\d{7,15}$");

    static {
        // Known Banks -> BANKING (Always IMPORTANT)
        String[] bankCodes = {
                "hdfc", "hdfcbk", "hdfcbank", "sbi", "sbiinb", "sbinin", "icici", "icicib", "icicibank",
                "axis", "axisbk", "canara", "canbnk", "canarabank", "iob", "indianbank", "indbnk", "pnb",
                "pnbsms", "bob", "bankofbaroda", "bobtxn", "unionbank", "uboi", "uco", "ucobank", "federal",
                "fedbk", "idfc", "idfcbank", "idbi", "idbibk", "yesbank", "yesbk", "kotak", "kotakb",
                "indusind", "indusb", "hsbc", "citi", "citibk", "boind", "mahabank", "ktkbnk", "kvb",
                "sib", "sibkl", "rbl", "rblbank", "dbs", "dbsbank", "stancat", "bandhan", "bandhanbk",
                "aubank", "ausmall", "paytmb", "airtelpay", "ippb", "equitas", "razorpay"
        };
        for (String code : bankCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.BANKING);

        // Known Govt -> GOVERNMENT (Always IMPORTANT)
        String[] govtCodes = {
                "uidai", "aadhaar", "digilocker", "diglkr", "passport", "passportseva", "gst", "gstn",
                "incometax", "itdept", "nsdl", "epfo", "epfigo", "esic", "npci", "tngovt", "tngov",
                "police", "court", "rto", "parivahan", "echallan", "bsnl", "indiapost", "irctc",
                "railways", "gov", "nrega", "pmkisan", "chennaicorp", "bbmp", "mcgm"
        };
        for (String code : govtCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.GOVERNMENT);

        // Known Payment Apps -> BANKING (Always IMPORTANT)
        String[] paymentCodes = {
                "phonepe", "gpay", "googlepay", "paytm", "bhim", "upi", "cred"
        };
        for (String code : paymentCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.BANKING);

        // Known Telecom -> TELECOM (Always BIN)
        String[] telecomCodes = {
                "jio", "jiotv", "jiocare", "airtel", "airtelinfo", "vi", "vodafone", "idea", "bsnl", "mtnl"
        };
        for (String code : telecomCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.TELECOM);

        // Known Delivery -> DELIVERY (Always BIN)
        String[] deliveryCodes = {
                "bluedart", "bluedt", "dtdc", "delhivery", "xpressbees", "ekart", "shadowfax",
                "swiggy", "zomato", "dhl", "fedex", "ecom", "dunzo", "zepto", "blinkit", "indiapostpkg"
        };
        for (String code : deliveryCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.DELIVERY);

        // Known E-commerce / Shopping -> SHOPPING (Always BIN)
        String[] shoppingCodes = {
                "amazon", "amzn", "flipkart", "fkrt", "myntra", "ajio", "nykaa", "meesho",
                "snapdeal", "tata-cliq", "tatacliq", "urbanic", "croma", "reliancedigital", "relian", "trends"
        };
        for (String code : shoppingCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.SHOPPING);

        // Known Education -> EDUCATION (Always IMPORTANT)
        String[] eduCodes = {
                "cbse", "nta", "byjus", "unacademy", "vedantu", "allen", "fiitjee", "du", "ignou",
                "upes", "amity", "srm", "vit", "bits"
        };
        for (String code : eduCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.EDUCATION);

        // Known Healthcare -> HEALTHCARE (Always IMPORTANT)
        String[] healthCodes = {
                "apollo", "maxhealth", "fortis", "practo", "pharmeasy", "1mg", "tata1mg",
                "metropolis", "lalpath", "thyrocare", "netmeds", "srl"
        };
        for (String code : healthCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.HEALTHCARE);

        // Known Utilities -> BILLS_UTILITIES (Always IMPORTANT)
        String[] utilityCodes = {
                "tneb", "bescom", "mahadiscom", "cesc", "tatapower", "adani", "igl", "mgl", "mahagas"
        };
        for (String code : utilityCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.BILLS_UTILITIES);

        // Known Travel & Airlines -> TRAVEL (Always IMPORTANT)
        String[] travelCodes = {
                "irctcticket", "indigo", "airindia", "spicejet", "vistara", "akasa", "gofirst",
                "makemytrip", "goibibo", "yatra", "redbus", "abhibus", "uber", "ola", "rapido"
        };
        for (String code : travelCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.TRAVEL);

        // Known Auth & Security Services -> OTP (Always IMPORTANT)
        String[] authCodes = {
                "google", "microsoft", "apple", "github", "gitlab", "linkedin",
                "facebook", "instagram", "whatsapp", "telegram", "otp", "verification"
        };
        for (String code : authCodes) KNOWN_EXACT_SENDERS.put(code, SmsCategory.OTP);
    }

    /**
     * Strips 2-letter telecom header prefixes (e.g. VM-HDFCBK -> HDFCBK, AX-SBIINB -> SBIINB).
     */
    /**
     * Strips 2-letter telecom header prefixes (e.g. VM-HDFCBK -> HDFCBK, AT-650003-P -> 650003-P).
     */
    public static String stripSenderPrefix(String address) {
        if (address == null || address.trim().isEmpty()) return "";
        String clean = address.trim();
        int dashIndex = clean.indexOf('-');
        if (dashIndex == 2) {
            return clean.substring(3);
        }
        return clean;
    }

    /**
     * Checks if sender matches personal phone contact or 10-digit number.
     */
    public static boolean isPersonalSender(String address, boolean isContact) {
        if (isContact) return true;
        if (address == null) return false;
        String clean = address.replaceAll("[\\s\\-\\(\\)]", "");
        return PERSONAL_PHONE_PATTERN.matcher(clean).matches();
    }

    /**
     * Analyzes sender ID to return matched provider category and score (+100 for trusted providers, +60 for commercial shopping senders).
     */
    public SenderMatch analyzeSender(String rawAddress, boolean isContact) {
        if (rawAddress == null || rawAddress.trim().isEmpty()) {
            return null;
        }

        if (isContact) {
            return new SenderMatch(SmsCategory.PERSONAL, "Saved Contact", 100);
        }

        String stripped = stripSenderPrefix(rawAddress);
        String normalized = stripped.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        String lowerRaw = rawAddress.toLowerCase(Locale.ROOT).trim();
        String lowerStripped = stripped.toLowerCase(Locale.ROOT).trim();

        if (isPersonalSender(rawAddress, false)) {
            return new SenderMatch(SmsCategory.PERSONAL, "Personal Mobile Number", 100);
        }

        // TELECOM PROVIDER GROUP (Always BIN) - Checked FIRST before general registry
        if (lowerRaw.startsWith("at-") || lowerRaw.contains("airtel") || lowerStripped.contains("airtel")) {
            return new SenderMatch(SmsCategory.TELECOM, "Airtel", 100);
        }
        if (lowerRaw.contains("jio") || lowerStripped.contains("jio")) {
            return new SenderMatch(SmsCategory.TELECOM, "Jio", 100);
        }
        if (lowerRaw.endsWith("-vi") || lowerStripped.equals("vi") || lowerRaw.contains("vodafone") || lowerRaw.contains("voda")) {
            String name = (lowerRaw.contains("vodafone") || lowerRaw.contains("voda")) ? "Vodafone" : "Vi";
            return new SenderMatch(SmsCategory.TELECOM, name, 100);
        }
        if (lowerRaw.contains("idea") || lowerStripped.contains("idea")) {
            return new SenderMatch(SmsCategory.TELECOM, "Idea", 100);
        }
        if (lowerRaw.contains("bsnl") || lowerStripped.contains("bsnl")) {
            return new SenderMatch(SmsCategory.TELECOM, "BSNL", 100);
        }
        if (lowerRaw.contains("mtnl") || lowerStripped.contains("mtnl")) {
            return new SenderMatch(SmsCategory.TELECOM, "MTNL", 100);
        }

        // 1. First Pass: Exact key match in known senders registry
        if (KNOWN_EXACT_SENDERS.containsKey(normalized)) {
            SmsCategory cat = KNOWN_EXACT_SENDERS.get(normalized);
            String providerName = formatProviderName(normalized, stripped, cat);
            int score = (cat == SmsCategory.SHOPPING) ? 60 : 100;
            return new SenderMatch(cat, providerName, score);
        }

        // 2. Second Pass: Substring / Prefix match in known senders registry
        for (Map.Entry<String, SmsCategory> entry : KNOWN_EXACT_SENDERS.entrySet()) {
            String key = entry.getKey();
            if ((key.length() >= 4 && normalized.contains(key)) || normalized.startsWith(key)) {
                String providerName = formatProviderName(key, stripped, entry.getValue());
                int score = (entry.getValue() == SmsCategory.SHOPPING) ? 60 : 100;
                return new SenderMatch(entry.getValue(), providerName, score);
            }
        }

        // Partial pattern matching on raw stripped sender string
        if (lowerStripped.contains("bk") || lowerStripped.contains("bank") || lowerStripped.contains("fin")) {
            return new SenderMatch(SmsCategory.BANKING, stripped + " Bank", 100);
        }
        if (lowerStripped.contains("gov") || lowerStripped.contains("nic")) {
            return new SenderMatch(SmsCategory.GOVERNMENT, stripped + " Govt Service", 100);
        }
        if (lowerStripped.contains("edu") || lowerStripped.contains("sch") || lowerStripped.contains("col")) {
            return new SenderMatch(SmsCategory.EDUCATION, stripped + " Education", 100);
        }
        if (lowerStripped.contains("hosp") || lowerStripped.contains("med") || lowerStripped.contains("lab")) {
            return new SenderMatch(SmsCategory.HEALTHCARE, stripped + " Healthcare", 100);
        }

        // Catch-all Telecom Operator Headers (e.g. AD-650003-S, JM-650003) -> TELECOM (Always BIN)
        if (lowerRaw.startsWith("ad-") || lowerRaw.startsWith("am-") ||
            lowerRaw.startsWith("jm-") || lowerRaw.startsWith("jd-") || lowerRaw.startsWith("jk-") ||
            lowerRaw.startsWith("vm-") || lowerRaw.startsWith("vk-") ||
            lowerRaw.startsWith("bz-") || lowerRaw.startsWith("bp-") || lowerRaw.startsWith("cp-") ||
            lowerRaw.startsWith("dm-") || lowerRaw.startsWith("ta-") || lowerRaw.startsWith("td-")) {
            return new SenderMatch(SmsCategory.TELECOM, "Telecom Service Provider", 100);
        }
        if (lowerStripped.contains("cour") || lowerStripped.contains("exp") || lowerStripped.contains("ship")) {
            return new SenderMatch(SmsCategory.DELIVERY, stripped + " Delivery", 100);
        }

        return null;
    }

    private static final Map<String, String> FRIENDLY_PROVIDER_NAMES = new HashMap<>();
    static {
        FRIENDLY_PROVIDER_NAMES.put("hdfc", "HDFC Bank");
        FRIENDLY_PROVIDER_NAMES.put("hdfcbk", "HDFC Bank");
        FRIENDLY_PROVIDER_NAMES.put("sbi", "SBI Bank");
        FRIENDLY_PROVIDER_NAMES.put("sbiinb", "SBI Bank");
        FRIENDLY_PROVIDER_NAMES.put("icici", "ICICI Bank");
        FRIENDLY_PROVIDER_NAMES.put("axis", "Axis Bank");
        FRIENDLY_PROVIDER_NAMES.put("canara", "Canara Bank");
        FRIENDLY_PROVIDER_NAMES.put("canbnk", "Canara Bank");
        FRIENDLY_PROVIDER_NAMES.put("pnb", "PNB Bank");
        FRIENDLY_PROVIDER_NAMES.put("bob", "Bank of Baroda");
        FRIENDLY_PROVIDER_NAMES.put("uidai", "UIDAI Aadhaar");
        FRIENDLY_PROVIDER_NAMES.put("digilocker", "DigiLocker");
        FRIENDLY_PROVIDER_NAMES.put("amazon", "Amazon Delivery");
        FRIENDLY_PROVIDER_NAMES.put("flipkart", "Flipkart Delivery");
        FRIENDLY_PROVIDER_NAMES.put("bluedart", "BlueDart Courier");
        FRIENDLY_PROVIDER_NAMES.put("bluedt", "BlueDart Courier");
        FRIENDLY_PROVIDER_NAMES.put("google", "Google Auth");
        FRIENDLY_PROVIDER_NAMES.put("jio", "Jio Telecom");
        FRIENDLY_PROVIDER_NAMES.put("airtel", "Airtel Telecom");
        FRIENDLY_PROVIDER_NAMES.put("tneb", "TNEB Electricity");
        FRIENDLY_PROVIDER_NAMES.put("apollo", "Apollo Healthcare");
        FRIENDLY_PROVIDER_NAMES.put("myntra", "Myntra Shopping");
    }

    private String formatProviderName(String key, String senderId, SmsCategory category) {
        if (FRIENDLY_PROVIDER_NAMES.containsKey(key)) {
            return FRIENDLY_PROVIDER_NAMES.get(key);
        }
        return senderId + " (" + category.getDisplayName() + ")";
    }
}
