package com.example.uniquemessage.data.classification;

import android.util.Log;

import com.example.uniquemessage.ai.GeminiClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class HybridConversationClassifier {

    private static final String TAG = "HybridClassifier";

    private final SenderAnalyzer senderAnalyzer;
    private final ContentAnalyzer contentAnalyzer;
    private final PatternRecognizer patternRecognizer;
    private final GeminiClient geminiClient;

    // Fast memory cache for thread classifications
    private static final Map<String, ClassificationResult> CLASSIFICATION_CACHE = new ConcurrentHashMap<>();

    public HybridConversationClassifier() {
        this(new SenderAnalyzer(), new ContentAnalyzer(), new PatternRecognizer(), new GeminiClient());
    }

    public HybridConversationClassifier(SenderAnalyzer senderAnalyzer, ContentAnalyzer contentAnalyzer, PatternRecognizer patternRecognizer, GeminiClient geminiClient) {
        this.senderAnalyzer = senderAnalyzer;
        this.contentAnalyzer = contentAnalyzer;
        this.patternRecognizer = patternRecognizer;
        this.geminiClient = geminiClient;
    }

    public ClassificationResult classifyThreadLocalOnly(String address, String sampleBody, boolean isContact) {
        List<String> messages = sampleBody != null ? Collections.singletonList(sampleBody) : Collections.emptyList();
        return computeClassification(address, messages, isContact, false, false);
    }

    public ClassificationResult classifyThreadLocalOnly(String address, List<String> messageBodies, boolean isContact, boolean userOverride) {
        return computeClassification(address, messageBodies, isContact, userOverride, false);
    }

    public ClassificationResult classifyThread(String address, String sampleBody, boolean isContact) {
        List<String> messages = sampleBody != null ? Collections.singletonList(sampleBody) : Collections.emptyList();
        return classifyThread(address, messages, isContact, false);
    }

    public ClassificationResult classifyThread(String address, List<String> messageBodies, boolean isContact) {
        return classifyThread(address, messageBodies, isContact, false);
    }

    public ClassificationResult classifyThread(String address, List<String> messageBodies, boolean isContact, boolean userOverride) {
        String cacheKey = buildCacheKey(address, messageBodies, isContact, userOverride);
        if (!com.example.uniquemessage.ai.TranslationService.DEVELOPMENT_MODE) {
            ClassificationResult cached = CLASSIFICATION_CACHE.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }

        ClassificationResult result = computeClassification(address, messageBodies, isContact, userOverride, true);
        if (!com.example.uniquemessage.ai.TranslationService.DEVELOPMENT_MODE) {
            CLASSIFICATION_CACHE.put(cacheKey, result);
        }
        return result;
    }

    private ClassificationResult computeClassification(String address, List<String> messageBodies, boolean isContact, boolean userOverride, boolean allowAiFallback) {
        String rawAddress = address != null ? address.trim() : "";
        String combinedText = combineMessages(messageBodies);
        String lowerText = combinedText.toLowerCase(Locale.ROOT);

        Map<SmsCategory, Integer> categoryScores = new EnumMap<>(SmsCategory.class);
        for (SmsCategory cat : SmsCategory.values()) {
            categoryScores.put(cat, 0);
        }

        List<String> matchedKeywords = new ArrayList<>();
        List<String> regexMatches = new ArrayList<>();
        List<String> reasons = new ArrayList<>();
        String matchedSender = "";

        // 1. SENDER ANALYSIS
        SenderAnalyzer.SenderMatch senderMatch = senderAnalyzer.analyzeSender(rawAddress, isContact);
        if (senderMatch != null) {
            matchedSender = senderMatch.providerName;
            categoryScores.put(senderMatch.category, categoryScores.get(senderMatch.category) + senderMatch.score);
            reasons.add("Sender matched " + senderMatch.providerName);
        }

        // 2. CONTENT ANALYSIS (Multi-Category Independent Scoring)
        if (!combinedText.isEmpty()) {
            Map<SmsCategory, ContentAnalyzer.CategoryScore> contentScores = contentAnalyzer.analyzeText(combinedText);
            for (Map.Entry<SmsCategory, ContentAnalyzer.CategoryScore> entry : contentScores.entrySet()) {
                SmsCategory cat = entry.getKey();
                ContentAnalyzer.CategoryScore cs = entry.getValue();
                categoryScores.put(cat, categoryScores.get(cat) + cs.score);
                for (String kw : cs.matchedKeywords) {
                    matchedKeywords.add("\"" + kw + "\" keyword");
                    reasons.add("\"" + kw + "\" keyword");
                }
            }

            // 3. REGEX PATTERN RECOGNITION
            List<PatternRecognizer.PatternMatchResult> patternResults = patternRecognizer.analyzePatterns(combinedText);
            for (PatternRecognizer.PatternMatchResult pm : patternResults) {
                if (pm.relevantCategory != null) {
                    categoryScores.put(pm.relevantCategory, categoryScores.get(pm.relevantCategory) + pm.bonusScore);
                }
                regexMatches.add(pm.patternName + " detected");
                reasons.add(pm.patternName + " detected");
            }
        }

        // 4. DETERMINE WINNING CATEGORY (Highest Score with Explicit Priority Tie Breaking)
        SmsCategory topCategory = SmsCategory.GENERAL;
        int maxScore = 0;

        for (Map.Entry<SmsCategory, Integer> entry : categoryScores.entrySet()) {
            SmsCategory cat = entry.getKey();
            int score = entry.getValue();
            if (score > maxScore) {
                maxScore = score;
                topCategory = cat;
            } else if (score == maxScore && score > 0) {
                if (getCategoryPriority(cat) < getCategoryPriority(topCategory)) {
                    topCategory = cat;
                }
            }
        }

        // Default baseline handling
        if (maxScore == 0) {
            if (SenderAnalyzer.isPersonalSender(rawAddress, isContact)) {
                topCategory = SmsCategory.PERSONAL;
                maxScore = 60;
                reasons.add("Personal mobile number/contact");
            } else {
                topCategory = SmsCategory.GENERAL;
                reasons.add("Unrecognized sender and general text");
            }
        }

        boolean aiVerified = false;
        String aiResult = "";

        // 5. AI FALLBACK FOR UNKNOWN PROVIDERS (Using ONLY Privacy-Masked SMS)
        if (allowAiFallback && maxScore < 70 && geminiClient != null && !combinedText.isEmpty()) {
            try {
                String maskedText = com.example.uniquemessage.ai.PrivacyFilter.sanitizeForAI(combinedText);
                String aiCategoryStr = geminiClient.classifyCategory(maskedText);
                SmsCategory aiCategory = SmsCategory.fromDisplayName(aiCategoryStr);
                if (aiCategory != SmsCategory.GENERAL) {
                    topCategory = aiCategory;
                    maxScore = Math.max(85, maxScore + 25);
                    aiVerified = true;
                    aiResult = aiCategory.getDisplayName();
                    reasons.add("AI semantic model categorized privacy-masked message as " + aiCategory.getDisplayName());
                }
            } catch (com.example.uniquemessage.ai.GeminiClient.QuotaExceededException qee) {
                safeLogW(TAG, "Gemini AI classification fallback skipped due to HTTP 429 quota limit: " + qee.getMessage());
            } catch (Throwable t) {
                safeLogW(TAG, "Gemini AI fallback skipped or failed: " + t.getMessage());
            }
        }

        // 6. EVALUATE BOOLEAN isImportant FLAG (STRICT PROVIDER DEFAULTS)
        boolean isImportant = evaluateIsImportantFlag(topCategory, maxScore, rawAddress, lowerText, isContact, userOverride, matchedKeywords, regexMatches);

        String explanation = ClassificationResult.buildFormattedExplanation(topCategory, isImportant, maxScore, reasons, aiVerified);

        try {
            Log.d("AI_AUDIT", "----------------------------------------");
            Log.d("AI_AUDIT", "FEATURE: Classification");
            Log.d("AI_AUDIT", "Provider: " + (matchedSender != null && !matchedSender.isEmpty() ? matchedSender : rawAddress));
            Log.d("AI_AUDIT", "Rule-based result: " + topCategory.getDisplayName() + " (Score: " + maxScore + ")");
            Log.d("AI_AUDIT", "AI result: " + (aiVerified ? aiResult : "Skipped (Local rule decision)"));
            Log.d("AI_AUDIT", "Final result: Category = " + topCategory.getDisplayName() + ", Important = " + isImportant);
            Log.d("AI_AUDIT", "----------------------------------------");
        } catch (Throwable ignored) {}

        return new ClassificationResult(
                topCategory,
                isImportant,
                maxScore,
                matchedSender,
                matchedKeywords,
                regexMatches,
                aiResult,
                explanation,
                reasons,
                aiVerified
        );
    }

    /**
     * Strict evaluation of the boolean isImportant flag.
     * Always IMPORTANT: Banks, Government, Healthcare, Education, Payment Apps, Auth, Travel, Personal.
     * Always BIN: Telecom, Shopping, Delivery, Food, Promotions, Spam.
     */
    private boolean evaluateIsImportantFlag(SmsCategory category, int score, String rawAddress, String lowerText, boolean isContact, boolean userOverride, List<String> keywords, List<String> regexes) {
        if (userOverride) {
            return true;
        }

        // Always BIN Categories
        if (category == SmsCategory.TELECOM || category == SmsCategory.SHOPPING || category == SmsCategory.DELIVERY || category == SmsCategory.PROMOTIONS || category == SmsCategory.SPAM) {
            return false;
        }

        // Always IMPORTANT Categories
        switch (category) {
            case OTP:
            case BANKING:
            case GOVERNMENT:
            case HEALTHCARE:
            case EDUCATION:
            case TRAVEL:
            case BILLS_UTILITIES:
            case WORK:
            case PERSONAL:
            case GENERAL:
            default:
                return true;
        }
    }

    private boolean containsRegexName(List<String> regexes, String term) {
        if (regexes == null) return false;
        for (String r : regexes) {
            if (r.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    public ClassificationResult reevaluateThreadCategory(String currentCategory, boolean currentIsImportant, int currentScore, String address, List<String> messageBodies, boolean isContact) {
        ClassificationResult newResult = classifyThread(address, messageBodies, isContact);

        if (currentCategory == null || currentCategory.isEmpty()) {
            return newResult;
        }

        SmsCategory currentCat = SmsCategory.fromDisplayName(currentCategory);

        // Hysteresis: Keep existing category unless new category score >= 80 or new score exceeds current by +15
        if (currentCat != newResult.getCategory() && newResult.getConfidenceScore() < 80) {
            if (newResult.getConfidenceScore() < (currentScore + 15)) {
                List<String> retainedReasons = new ArrayList<>(newResult.getReasons());
                retainedReasons.add(0, "Retained existing category " + currentCat.getDisplayName() + " due to hysteresis");
                String explanation = ClassificationResult.buildFormattedExplanation(currentCat, currentIsImportant, currentScore, retainedReasons, newResult.isAiVerified());
                return new ClassificationResult(
                        currentCat,
                        currentIsImportant,
                        currentScore,
                        newResult.getMatchedSender(),
                        newResult.getMatchedKeywords(),
                        newResult.getRegexMatches(),
                        newResult.getAiResult(),
                        explanation,
                        retainedReasons,
                        newResult.isAiVerified()
                );
            }
        }

        return newResult;
    }

    private static void safeLogW(String tag, String msg) {
        try {
            Log.w(tag, msg);
        } catch (Throwable ignored) {
            // Ignored in non-Android unit test environment
        }
    }

    public static void clearCache() {
        CLASSIFICATION_CACHE.clear();
    }

    private String buildCacheKey(String address, List<String> messageBodies, boolean isContact, boolean userOverride) {
        StringBuilder sb = new StringBuilder();
        sb.append(address != null ? address.trim().toLowerCase() : "").append("|");
        sb.append(isContact ? "contact" : "nocontact").append("|");
        sb.append(userOverride ? "override" : "nooverride").append("|");
        if (messageBodies != null && !messageBodies.isEmpty()) {
            sb.append(messageBodies.size()).append("|");
            String last = messageBodies.get(messageBodies.size() - 1);
            sb.append(last != null ? last.hashCode() : 0);
        }
        return sb.toString();
    }

    private String combineMessages(List<String> messageBodies) {
        if (messageBodies == null || messageBodies.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        int start = Math.max(0, messageBodies.size() - 5);
        for (int i = start; i < messageBodies.size(); i++) {
            String msg = messageBodies.get(i);
            if (msg != null && !msg.trim().isEmpty()) {
                sb.append(msg).append(" ");
            }
        }
        return sb.toString().trim();
    }

    private int getCategoryPriority(SmsCategory category) {
        if (category == null) return 999;
        switch (category) {
            case OTP: return 1;
            case BANKING: return 2;
            case GOVERNMENT: return 3;
            case HEALTHCARE: return 4;
            case EDUCATION: return 5;
            case PERSONAL: return 6;
            case TELECOM: return 7;
            case DELIVERY: return 8;
            case SHOPPING: return 9;
            case BILLS_UTILITIES: return 10;
            case TRAVEL: return 11;
            case GENERAL: return 12;
            default: return 99;
        }
    }
}
