package com.example.uniquemessage.ai;

import android.text.TextUtils;
import android.util.Log;

import com.example.uniquemessage.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class GeminiClient {
    private static final String TAG = "GeminiClient";
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent?key=";
    private static final int TIMEOUT_MS = 15000;

    private static final String PROMPT_TEMPLATE = 
            "You are a friendly Tamil-speaking assistant talking to a family member at home.\n\n" +
            "Your task is to rewrite the following English SMS into warm, natural, everyday conversational Tamil (பேச்சுத் தமிழ்).\n\n" +
            "RULES:\n" +
            "1. NEVER perform word-for-word translation. Never sound like Google Translate or textbook Tamil.\n" +
            "2. UNDERSTAND PLACEHOLDERS: Words inside brackets like [OTP], [ACCOUNT_NUMBER], [CARD_NUMBER], [PHONE_NUMBER], [EMAIL], [REFERENCE_ID], [TRANSACTION_ID], [UPI_ID], [LINK] represent hidden private information. NEVER output these literal bracketed placeholders or English terms like 'ACCOUNT_NUMBER' or '[OTP]'. Instead, express what they represent naturally in spoken Tamil (e.g. for [ACCOUNT_NUMBER] say வங்கிக் கணக்கு, for [OTP] say OTP / சரிபார்ப்புக் குறியீடு).\n" +
            "3. PRESERVE: Preserve provider names (e.g. HDFC, SBI, Google, Amazon), dates, times, amounts, and non-sensitive numbers intact.\n" +
            "4. OUTPUT ONLY: Return ONLY the natural conversational Tamil text. Do not include English explanations.\n\n" +
            "SMS:\n\n";

    private static final String EXPLAIN_PROMPT_TEMPLATE =
            "You are a helpful Tamil AI assistant explaining an SMS to your parents or grandparents in warm, simple, everyday spoken Tamil (பேச்சுத் தமிழ்).\n\n" +
            "RULES:\n" +
            "1. NEVER TRANSLATE sentence by sentence. NEVER perform literal translation.\n" +
            "2. EXPLAIN THE FOLLOWING IN MAXIMUM 60 WORDS:\n" +
            "   • What happened or why this message was sent.\n" +
            "   • Whether any action is required. If yes, explain what action; if no, clearly tell the user no action is required.\n" +
            "3. UNDERSTAND PLACEHOLDERS: NEVER mention or output bracketed placeholders like [OTP], [ACCOUNT_NUMBER], [REFERENCE_ID], [TRANSACTION_ID]. Explain what happened naturally in spoken Tamil.\n" +
            "4. Return ONLY the short human-like Tamil explanation.\n\n" +
            "SMS:\n\n";

    public String translateToTamil(String smsText) throws Exception {
        Log.d("AI_AUDIT", "----------------------------------------");
        Log.d("AI_AUDIT", "FEATURE: Translation");
        Log.d("AI_AUDIT", "Prompt being sent:\n" + PROMPT_TEMPLATE);
        Log.d("AI_AUDIT", "Masked message being sent:\n" + smsText);
        String res = generateContent("Translation", PROMPT_TEMPLATE, smsText);
        Log.d("AI_AUDIT", "Raw Gemini response:\n" + res);
        Log.d("AI_AUDIT", "----------------------------------------");
        return res;
    }

    public String explainInTamil(String smsText) throws Exception {
        Log.d("AI_AUDIT", "----------------------------------------");
        Log.d("AI_AUDIT", "FEATURE: Explanation");
        Log.d("AI_AUDIT", "Prompt being sent:\n" + EXPLAIN_PROMPT_TEMPLATE);
        Log.d("AI_AUDIT", "Masked message being sent:\n" + smsText);
        String res = generateContent("Explanation", EXPLAIN_PROMPT_TEMPLATE, smsText);
        Log.d("AI_AUDIT", "Raw Gemini response:\n" + res);
        Log.d("AI_AUDIT", "----------------------------------------");
        return res;
    }

    private static final String CLASSIFY_PROMPT_TEMPLATE =
            "Classify the following SMS message into EXACTLY ONE of these categories:\n" +
            "Personal, OTP, Banking, Government, Education, Shopping, Delivery, Healthcare, Telecom, Bills & Utilities, Travel, Work, Promotions, Spam, General.\n\n" +
            "Rules:\n" +
            "- Return ONLY the category name matching one of the options listed above.\n" +
            "- Do not add any extra text or punctuation.\n\n" +
            "SMS:\n";

    public String classifyCategory(String smsText) throws Exception {
        Log.d("AI_AUDIT", "----------------------------------------");
        Log.d("AI_AUDIT", "FEATURE: Classification");
        Log.d("AI_AUDIT", "Prompt being sent:\n" + CLASSIFY_PROMPT_TEMPLATE);
        Log.d("AI_AUDIT", "Masked message being sent:\n" + smsText);
        String res = generateContent("Classification", CLASSIFY_PROMPT_TEMPLATE, smsText);
        Log.d("AI_AUDIT", "Raw Gemini response:\n" + res);
        Log.d("AI_AUDIT", "----------------------------------------");
        return res;
    }

    private String generateContent(String featureName, String promptTemplate, String smsText) throws Exception {
        return generateContent(promptTemplate + (smsText != null ? smsText : ""));
    }

    public static class QuotaExceededException extends Exception {
        public QuotaExceededException(String message) {
            super(message);
        }
    }

    private String generateContent(String fullPrompt) throws Exception {
        String apiKey = BuildConfig.GEMINI_API_KEY;
        if (TextUtils.isEmpty(apiKey)) {
            throw new IllegalArgumentException("Invalid API key.");
        }

        String fullUrl = API_URL + apiKey;
        URL url = new URL(fullUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setDoInput(true);
        conn.setDoOutput(true);

        // Construct JSON Payload
        JSONObject textPart = new JSONObject();
        textPart.put("text", fullPrompt);

        JSONArray partsArray = new JSONArray();
        partsArray.put(textPart);

        JSONObject contentObj = new JSONObject();
        contentObj.put("parts", partsArray);

        JSONArray contentsArray = new JSONArray();
        contentsArray.put(contentObj);

        JSONObject requestJson = new JSONObject();
        requestJson.put("contents", contentsArray);

        byte[] outputBytes = requestJson.toString().getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(outputBytes, 0, outputBytes.length);
        }

        int responseCode = conn.getResponseCode();
        Log.d(TAG, "Gemini API Response Code: " + responseCode);

        InputStream inputStream;
        if (responseCode == HttpURLConnection.HTTP_OK) {
            inputStream = conn.getInputStream();
        } else {
            inputStream = conn.getErrorStream();
        }

        if (inputStream == null) {
            if (responseCode == 429) {
                Log.e(TAG, "Gemini API HTTP 429 Rate Limit Exceeded. Quota limits reached.");
                throw new QuotaExceededException("Gemini API quota exceeded. Please try again later.");
            }
            throw new Exception("Empty response from server (HTTP " + responseCode + ")");
        }

        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }

        String responseStr = builder.toString();

        if (responseCode == 429) {
            Log.e(TAG, "Gemini API HTTP 429 Rate Limit Exceeded. Full Error Payload:\n" + responseStr);
            throw new QuotaExceededException("Gemini API quota exceeded. Please try again later.");
        }

        if (responseCode != HttpURLConnection.HTTP_OK) {
            Log.e(TAG, "Gemini API Error Response (HTTP " + responseCode + "): " + responseStr);
            throw new Exception("Gemini API call failed with status: " + responseCode);
        }

        // Parse Response JSON
        JSONObject responseJson = new JSONObject(responseStr);
        JSONArray candidates = responseJson.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new Exception("Empty candidates in response");
        }

        JSONObject firstCandidate = candidates.getJSONObject(0);
        JSONObject content = firstCandidate.optJSONObject("content");
        if (content == null) {
            throw new Exception("Empty content in candidate");
        }

        JSONArray parts = content.optJSONArray("parts");
        if (parts == null || parts.length() == 0) {
            throw new Exception("Empty parts in candidate content");
        }

        String resultText = parts.getJSONObject(0).optString("text", "").trim();
        if (resultText.isEmpty()) {
            throw new Exception("Empty translation result text");
        }

        return resultText;
    }
}
