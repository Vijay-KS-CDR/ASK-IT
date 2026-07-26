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
            "You are an expert Tamil linguist.\n\n" +
            "Your task is to rewrite English SMS messages into natural conversational Tamil.\n\n" +
            "Rules:\n\n" +
            "• Produce natural, conversational Tamil.\n" +
            "• Never perform word-for-word translation.\n" +
            "• Preserve the exact meaning.\n" +
            "• Never modify OTPs.\n" +
            "• Never modify account numbers.\n" +
            "• Never modify transaction IDs.\n" +
            "• Never modify URLs.\n" +
            "• Never modify dates.\n" +
            "• Never modify phone numbers.\n" +
            "• Never modify currency values.\n" +
            "• Do NOT explain the message.\n" +
            "• Do NOT summarize.\n" +
            "• Do NOT add any additional information.\n" +
            "• Return ONLY the Tamil translation.\n\n" +
            "SMS:\n\n";

    private static final String EXPLAIN_PROMPT_TEMPLATE =
            "You are a helpful AI assistant. Explain the following SMS message clearly in simple, natural spoken Tamil (பேச்சுத் தமிழ்) as used in everyday conversation in 2-3 short sentences. Do not use complex formal written Tamil:\n\n";

    public String translateToTamil(String smsText) throws Exception {
        return generateContent(PROMPT_TEMPLATE + (smsText != null ? smsText : ""));
    }

    public String explainInTamil(String smsText) throws Exception {
        return generateContent(EXPLAIN_PROMPT_TEMPLATE + (smsText != null ? smsText : ""));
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

        if (responseCode != HttpURLConnection.HTTP_OK) {
            Log.e(TAG, "Gemini API Error Response: " + responseStr);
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
