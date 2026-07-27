package com.example.uniquemessage.data.classification;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PatternRecognizer {

    public static class PatternMatchResult {
        public final String patternName;
        public final String matchedValue;
        public final int bonusScore;
        public final SmsCategory relevantCategory;

        public PatternMatchResult(String patternName, String matchedValue, int bonusScore, SmsCategory relevantCategory) {
            this.patternName = patternName;
            this.matchedValue = matchedValue;
            this.bonusScore = bonusScore;
            this.relevantCategory = relevantCategory;
        }
    }

    private static final Pattern OTP_PATTERN = Pattern.compile("(?i)\\b(?:otp|code|verification|passcode|secret|pin)\\b.*\\b(\\d{4,8})\\b|\\b(\\d{4,8})\\b.*\\b(?:otp|code|verification|passcode|secret|pin)\\b");
    private static final Pattern CURRENCY_PATTERN = Pattern.compile("(?i)(?:Rs\\.?|INR|₹|\\$)\\s*\\d+(?:,\\d+)*(?:\\.\\d{1,2})?");
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile("(?i)\\b(?:a/c|acct|account)\\s*(?:no\\.?)?\\s*[x\\*]*\\d{3,6}\\b|\\b[x\\*]{2,}\\d{3,4}\\b");
    private static final Pattern TXN_ID_PATTERN = Pattern.compile("(?i)\\b(?:txn|transaction|ref|rrn|upi\\s*ref|imps|neft|utr)\\s*[:#-]?\\s*([a-z0-9]{6,20})\\b");
    private static final Pattern DATE_PATTERN = Pattern.compile("(?i)\\b\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}\\b|\\b\\d{1,2}\\s+(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\b");
    private static final Pattern TRACKING_PATTERN = Pattern.compile("(?i)\\b(?:awb|tracking|waybill|shipment|order\\s*id)\\s*[:#-]?\\s*([a-z0-9]{6,20})\\b");
    private static final Pattern URL_PATTERN = Pattern.compile("(?i)\\b(?:https?://|www\\.)[a-z0-9+&@#/%?=~_|!:,.;]*[a-z0-9+&@#/%=~_|]");

    public List<PatternMatchResult> analyzePatterns(String text) {
        List<PatternMatchResult> matches = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            return matches;
        }

        // OTP pattern check
        Matcher otpMatcher = OTP_PATTERN.matcher(text);
        if (otpMatcher.find()) {
            String val = otpMatcher.group();
            matches.add(new PatternMatchResult("OTP Verification Code", val, 20, SmsCategory.OTP));
        }

        // Currency Amount check
        Matcher currMatcher = CURRENCY_PATTERN.matcher(text);
        if (currMatcher.find()) {
            matches.add(new PatternMatchResult("Transaction Amount", currMatcher.group(), 15, SmsCategory.BANKING));
        }

        // Account Number check
        Matcher acctMatcher = ACCOUNT_PATTERN.matcher(text);
        if (acctMatcher.find()) {
            matches.add(new PatternMatchResult("Account Number Pattern", acctMatcher.group(), 10, SmsCategory.BANKING));
        }

        // Transaction ID check
        Matcher txnMatcher = TXN_ID_PATTERN.matcher(text);
        if (txnMatcher.find()) {
            matches.add(new PatternMatchResult("Transaction Reference ID", txnMatcher.group(), 15, SmsCategory.BANKING));
        }

        // Date check
        Matcher dateMatcher = DATE_PATTERN.matcher(text);
        if (dateMatcher.find()) {
            matches.add(new PatternMatchResult("Date Pattern", dateMatcher.group(), 10, null));
        }

        // Delivery Tracking check
        Matcher trackMatcher = TRACKING_PATTERN.matcher(text);
        if (trackMatcher.find()) {
            matches.add(new PatternMatchResult("Delivery Tracking ID", trackMatcher.group(), 15, SmsCategory.DELIVERY));
        }

        // URL check
        Matcher urlMatcher = URL_PATTERN.matcher(text);
        if (urlMatcher.find()) {
            matches.add(new PatternMatchResult("Web URL Link", urlMatcher.group(), 10, null));
        }

        return matches;
    }
}
