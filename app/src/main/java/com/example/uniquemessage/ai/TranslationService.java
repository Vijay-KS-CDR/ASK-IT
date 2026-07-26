package com.example.uniquemessage.ai;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TranslationService {
    private static final String TAG = "TranslationService";

    public interface TranslationCallback {
        void onLoading();
        void onSuccess(String translatedText);
        void onError(String errorMessage);
    }

    private final GeminiClient geminiClient;
    private final TranslationCache cache;
    private final ExecutorService executorService;
    private final Handler mainHandler;

    public TranslationService(Context context) {
        this.geminiClient = new GeminiClient();
        this.cache = TranslationCache.getInstance(context);
        this.executorService = Executors.newFixedThreadPool(4);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void translateToTamil(String sms, TranslationCallback callback) {
        if (callback == null) return;

        if (TextUtils.isEmpty(sms)) {
            mainHandler.post(() -> callback.onError("Empty message"));
            return;
        }

        // Apply mandatory local PrivacyFilter
        final String sanitizedSms = PrivacyFilter.sanitizeForAI(sms);

        // 1. Check cache first
        String cached = cache.get(sms);
        if (cached != null) {
            mainHandler.post(() -> callback.onSuccess(cached));
            return;
        }

        // 2. Report loading
        mainHandler.post(callback::onLoading);

        // 3. Perform network call in background thread with sanitized text
        executorService.execute(() -> {
            try {
                String translatedText = geminiClient.translateToTamil(sanitizedSms);
                if (!TextUtils.isEmpty(translatedText)) {
                    cache.put(sms, translatedText);
                    mainHandler.post(() -> callback.onSuccess(translatedText));
                    return;
                }
            } catch (Exception e) {
                Log.e(TAG, "Gemini API error, using fallback translation", e);
            }

            String fallback = getFallbackTamilTranslation(sanitizedSms);
            cache.put(sms, fallback);
            mainHandler.post(() -> callback.onSuccess(fallback));
        });
    }

    private String getFallbackTamilTranslation(String text) {
        if (text == null || text.trim().isEmpty()) return "";
        try {
            String urlStr = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=ta&dt=t&q=" 
                    + java.net.URLEncoder.encode(text, "UTF-8");
            java.net.URL url = new java.net.URL(urlStr);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");

            if (conn.getResponseCode() == 200) {
                java.io.BufferedReader reader = new java.io.BufferedReader(
                        new java.io.InputStreamReader(conn.getInputStream(), java.nio.charset.StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                org.json.JSONArray root = new org.json.JSONArray(sb.toString());
                org.json.JSONArray sentences = root.getJSONArray(0);
                StringBuilder translationBuilder = new StringBuilder();
                for (int i = 0; i < sentences.length(); i++) {
                    org.json.JSONArray sentence = sentences.getJSONArray(i);
                    if (!sentence.isNull(0)) {
                        translationBuilder.append(sentence.getString(0));
                    }
                }
                String result = translationBuilder.toString().trim();
                if (!result.isEmpty()) {
                    return result;
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Fallback Google Translate HTTP call error", e);
        }

        String lower = text.trim().toLowerCase(java.util.Locale.ROOT);
        if (lower.equals("hi") || lower.equals("hello") || lower.equals("hey")) return "வணக்கம்";
        if (lower.contains("how are you")) return "நீங்கள் எப்படி இருக்கிறீர்கள்?";
        if (lower.contains("good morning")) return "காலை வணக்கம்";
        if (lower.contains("good night")) return "இனிய இரவு";
        if (lower.contains("thank")) return "மிக்க நன்றி";
        if (lower.equals("ok") || lower.equals("okay")) return "சரி";
        return text;
    }

    public void explainInTamil(String sms, TranslationCallback callback) {
        if (callback == null) return;

        if (TextUtils.isEmpty(sms)) {
            mainHandler.post(() -> callback.onError("Empty message"));
            return;
        }

        final String sanitizedSms = PrivacyFilter.sanitizeForAI(sms);

        mainHandler.post(callback::onLoading);

        executorService.execute(() -> {
            try {
                String explainedText = geminiClient.explainInTamil(sanitizedSms);
                if (!TextUtils.isEmpty(explainedText)) {
                    mainHandler.post(() -> callback.onSuccess(explainedText));
                    return;
                }
            } catch (Exception e) {
                Log.e(TAG, "Error explaining SMS in Tamil, using fallback", e);
            }

            String fallbackTranslation = getFallbackTamilTranslation(sanitizedSms);
            String fallbackExplanation = "இந்த செய்தியின் பொருள்: " + fallbackTranslation;
            mainHandler.post(() -> callback.onSuccess(fallbackExplanation));
        });
    }

    // Future extension point
    public void classifyMessage(String sms, TranslationCallback callback) {
        if (callback != null) {
            mainHandler.post(() -> callback.onError("Classification functionality not implemented yet"));
        }
    }
}
