package com.example.uniquemessage.ai;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mandatory Local Privacy Protection Layer for all AI requests.
 * Runs completely on-device using regex & pattern matching.
 * Replaces sensitive personal details while keeping non-sensitive
 * details like OTPs, amounts, dates, bank names, and delivery brands.
 */
public class PrivacyFilter {

    // Pre-compiled regex patterns (compiled once)
    private static final Pattern CARD_PATTERN = Pattern.compile(
            "\\b(\\d{4}[\\s\\-]?\\d{4}[\\s\\-]?\\d{4}[\\s\\-]?\\d{4}|[X\\*]{4}[\\s\\-]?[X\\*]{4}[\\s\\-]?[X\\*]{4}[\\s\\-]?\\d{4}|\\d{4}[\\s\\-]?[X\\*]{4}[\\s\\-]?[X\\*]{4}[\\s\\-]?\\d{4})\\b"
    );

    private static final Pattern ACCOUNT_PATTERN = Pattern.compile(
            "(?i)\\b(a/c|acct(\\s*no)?|account(\\s*no|\\s*number)?)\\s*[:\\-]?\\s*([A-Za-z0-9\\*X]*\\d[A-Za-z0-9\\*X]*)\\b"
    );

    private static final Pattern UPI_PATTERN = Pattern.compile(
            "(?i)\\b[A-Za-z0-9._%+-]+@(oksbi|ybl|ibl|paytm|upi|sbi|icici|hdfcbank|axisbank|barodampay|postbank|okaxis|okicici|okhdfcbank|apl|kotak|axl|dlb|allbank|waicici|washdfcbank|waaxisbank|wasbi|fbl|indus|kbl|federal|unionbank)\\b"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "(?i)\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b"
    );

    private static final Pattern REFERENCE_PATTERN = Pattern.compile(
            "(?i)\\b(txn(\\s*id|\\s*no)?|transaction(\\s*id)?|utr|reference(\\s*id|\\s*no)?|ref(\\s*id|\\s*no)?|rrn)\\s*[:\\-]?\\s*([A-Za-z0-9]{5,25})\\b"
    );

    private static final Pattern PAN_PATTERN = Pattern.compile(
            "\\b[A-Z]{5}\\d{4}[A-Z]\\b"
    );

    private static final Pattern IFSC_PATTERN = Pattern.compile(
            "\\b[A-Z]{4}0[A-Z0-9]{6}\\b"
    );

    private static final Pattern AADHAAR_PATTERN = Pattern.compile(
            "(?i)\\b(aadhaar|aadhar)?\\s*[:\\-]?\\s*(\\b\\d{4}[\\s\\-]\\d{4}[\\s\\-]\\d{4}\\b)\\b"
    );

    private static final Pattern CUSTOMER_ID_PATTERN = Pattern.compile(
            "(?i)\\b(customer\\s*id|cust\\s*id|customer\\s*number|client\\s*id)\\s*[:\\-]?\\s*([A-Za-z0-9\\-]+)\\b"
    );

    private static final Pattern CRN_PATTERN = Pattern.compile(
            "(?i)\\b(crn)\\s*[:\\-]?\\s*([A-Za-z0-9\\-]+)\\b"
    );

    private static final Pattern LOAN_PATTERN = Pattern.compile(
            "(?i)\\b(loan\\s*no|loan\\s*account|loan\\s*a/c)\\s*[:\\-]?\\s*([A-Za-z0-9\\-]+)\\b"
    );

    private static final Pattern POLICY_PATTERN = Pattern.compile(
            "(?i)\\b(policy\\s*number|policy\\s*no)\\s*[:\\-]?\\s*([A-Za-z0-9\\-]+)\\b"
    );

    private static final Pattern TRACKING_PATTERN = Pattern.compile(
            "(?i)\\b(awb|tracking\\s*id|consignment\\s*number)\\s*[:\\-]?\\s*([A-Za-z0-9\\-]+)\\b"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "(?i)\\b(\\+?91[\\-\\s]?)?[6-9]\\d{9}\\b"
    );

    private static final Pattern URL_PATTERN = Pattern.compile(
            "(?i)\\b(https?://|www\\.)[a-z0-9+&@#/%?=~_|!:,.;]*[a-z0-9+&@#/%=~_|]"
    );

    private static final Pattern AMOUNT_PATTERN = Pattern.compile(
            "(?i)(?:Rs\\.?|INR|₹|\\$)\\s*\\d+(?:,\\d+)*(?:\\.\\d{1,2})?"
    );

    private static final Pattern OTP_DIGITS_PATTERN = Pattern.compile(
            "(?i)\\b(otp|one\\s*time\\s*pass(word)?|verification\\s*code|security\\s*code|auth\\s*code|login\\s*code|passcode|secret\\s*code|confirm(ation)?\\s*code|pin)\\b[\\s:-]*(\\d{4,8})\\b"
    );

    private static final Pattern OTP_CONTEXT_PATTERN = Pattern.compile(
            "(?i)\\b(otp|one\\s*time\\s*pass(word)?|verification\\s*code|security\\s*code|auth\\s*code|login\\s*code|passcode|secret\\s*code|confirm(ation)?\\s*code)\\b"
    );

    /**
     * Sanitizes an SMS message locally before sending it to Gemini API.
     *
     * @param message Original raw SMS text
     * @return Sanitized text with sensitive identifiers replaced by tags
     */
    public static String sanitizeForAI(String message) {
        if (message == null || message.trim().isEmpty()) {
            return message;
        }

        String result = message;

        // 1. Mask URLs first
        result = URL_PATTERN.matcher(result).replaceAll("[LINK]");

        // 2. Mask Email
        result = EMAIL_PATTERN.matcher(result).replaceAll("[EMAIL]");

        // 3. Mask UPI ID
        result = UPI_PATTERN.matcher(result).replaceAll("[UPI_ID]");

        // 4. Mask Card Numbers (16-digit or masked format)
        result = CARD_PATTERN.matcher(result).replaceAll("[CARD_NUMBER]");

        // 5. Mask PAN
        result = PAN_PATTERN.matcher(result).replaceAll("[PAN]");

        // 6. Mask IFSC
        result = IFSC_PATTERN.matcher(result).replaceAll("[IFSC]");

        // 7. Mask Aadhaar Number
        Matcher aadhaarMatcher = AADHAAR_PATTERN.matcher(result);
        if (aadhaarMatcher.find()) {
            result = aadhaarMatcher.replaceAll("$1 [AADHAAR]").replaceAll("^\\s*\\[AADHAAR\\]", "[AADHAAR]").trim();
        }

        // 8. Mask Account Number
        Matcher accountMatcher = ACCOUNT_PATTERN.matcher(result);
        if (accountMatcher.find()) {
            result = accountMatcher.replaceAll("$1 [ACCOUNT_NUMBER]");
        }

        // 9. Mask Transaction / Reference IDs
        Matcher refMatcher = REFERENCE_PATTERN.matcher(result);
        if (refMatcher.find()) {
            result = refMatcher.replaceAll("$1 [REFERENCE_ID]");
        }

        // 10. Mask Customer ID
        Matcher custMatcher = CUSTOMER_ID_PATTERN.matcher(result);
        if (custMatcher.find()) {
            result = custMatcher.replaceAll("$1 [CUSTOMER_ID]");
        }

        // 11. Mask CRN
        Matcher crnMatcher = CRN_PATTERN.matcher(result);
        if (crnMatcher.find()) {
            result = crnMatcher.replaceAll("$1 [CRN]");
        }

        // 12. Mask Loan Number
        Matcher loanMatcher = LOAN_PATTERN.matcher(result);
        if (loanMatcher.find()) {
            result = loanMatcher.replaceAll("$1 [LOAN_ACCOUNT]");
        }

        // 13. Mask Policy Number
        Matcher policyMatcher = POLICY_PATTERN.matcher(result);
        if (policyMatcher.find()) {
            result = policyMatcher.replaceAll("$1 [POLICY_NUMBER]");
        }

        // 14. Mask Tracking Number
        Matcher trackingMatcher = TRACKING_PATTERN.matcher(result);
        if (trackingMatcher.find()) {
            result = trackingMatcher.replaceAll("$1 [TRACKING_ID]");
        }

        // 15. Mask OTP Digits
        Matcher otpMatcher = OTP_DIGITS_PATTERN.matcher(result);
        if (otpMatcher.find()) {
            result = otpMatcher.replaceAll("$1 [OTP]");
        }

        // 16. Mask Phone Numbers
        if (!OTP_CONTEXT_PATTERN.matcher(result).find()) {
            result = PHONE_PATTERN.matcher(result).replaceAll("[PHONE_NUMBER]");
        }

        return result;
    }
}
