package com.example.uniquemessage.data.classification;

import java.util.ArrayList;
import java.util.List;

public class ClassificationResult {
    private final SmsCategory category;
    private final boolean isImportant;
    private final int confidenceScore;
    private final String matchedSender;
    private final List<String> matchedKeywords;
    private final List<String> regexMatches;
    private final String aiResult;
    private final String explanation;
    private final List<String> reasons;
    private final boolean aiVerified;

    public ClassificationResult(SmsCategory category, boolean isImportant, int confidenceScore,
                                String matchedSender, List<String> matchedKeywords, List<String> regexMatches,
                                String aiResult, String explanation, List<String> reasons, boolean aiVerified) {
        this.category = category != null ? category : SmsCategory.GENERAL;
        this.isImportant = isImportant;
        this.confidenceScore = Math.max(0, Math.min(100, confidenceScore));
        this.matchedSender = matchedSender != null ? matchedSender : "";
        this.matchedKeywords = matchedKeywords != null ? new ArrayList<>(matchedKeywords) : new ArrayList<>();
        this.regexMatches = regexMatches != null ? new ArrayList<>(regexMatches) : new ArrayList<>();
        this.aiResult = aiResult != null ? aiResult : "";
        this.reasons = reasons != null ? new ArrayList<>(reasons) : new ArrayList<>();
        this.aiVerified = aiVerified;
        this.explanation = (explanation != null && !explanation.trim().isEmpty())
                ? explanation
                : buildFormattedExplanation(this.category, this.isImportant, this.confidenceScore, this.reasons, this.aiVerified);
    }

    public ClassificationResult(SmsCategory category, int confidenceScore, String explanation, List<String> reasons, boolean aiVerified) {
        this(category, category != null && category.getLegacyClassification().equals("IMPORTANT"), confidenceScore,
                "", null, null, "", explanation, reasons, aiVerified);
    }

    public SmsCategory getCategory() {
        return category;
    }

    public String getCategoryDisplayName() {
        return category.getDisplayName();
    }

    public boolean isImportant() {
        return isImportant;
    }

    public int getConfidenceScore() {
        return confidenceScore;
    }

    public String getMatchedSender() {
        return matchedSender;
    }

    public List<String> getMatchedKeywords() {
        return new ArrayList<>(matchedKeywords);
    }

    public List<String> getRegexMatches() {
        return new ArrayList<>(regexMatches);
    }

    public String getAiResult() {
        return aiResult;
    }

    public String getExplanation() {
        return explanation;
    }

    public List<String> getReasons() {
        return new ArrayList<>(reasons);
    }

    public boolean isAiVerified() {
        return aiVerified;
    }

    public String getLegacyClassification() {
        return category.getLegacyClassification(isImportant);
    }

    public static String buildFormattedExplanation(SmsCategory category, boolean isImportant, int score, List<String> reasons, boolean aiVerified) {
        StringBuilder sb = new StringBuilder();
        sb.append("Category: ").append(category.getDisplayName()).append("\n");
        sb.append("Important: ").append(isImportant).append("\n");
        sb.append("Confidence: ").append(score).append("%\n\n");
        sb.append("Reason:\n");

        if (reasons != null && !reasons.isEmpty()) {
            for (String r : reasons) {
                if (r.startsWith("✓")) {
                    sb.append(r).append("\n");
                } else {
                    sb.append("✓ ").append(r).append("\n");
                }
            }
        } else {
            sb.append("✓ Default baseline classification\n");
        }

        if (aiVerified) {
            sb.append("✓ Verified via Gemini AI semantic model\n");
        }

        return sb.toString().trim();
    }

    @Override
    public String toString() {
        return "ClassificationResult{" +
                "category=" + category +
                ", isImportant=" + isImportant +
                ", confidenceScore=" + confidenceScore +
                ", aiVerified=" + aiVerified +
                '}';
    }
}
