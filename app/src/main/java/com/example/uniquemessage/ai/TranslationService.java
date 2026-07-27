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
    public static boolean DEVELOPMENT_MODE = true;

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

        // 1. Check cache first (Bypassed if DEVELOPMENT_MODE is true)
        if (!DEVELOPMENT_MODE) {
            String cached = cache.get(sms);
            if (cached != null) {
                Log.d("AI_AUDIT", "[AI_AUDIT] FEATURE: Translation - Cache HIT! Returning cached text without calling Gemini API.");
                Log.d("AI_AUDIT", "[AI_AUDIT] FEATURE: Translation - Final text displayed in UI:\n" + cached);
                mainHandler.post(() -> callback.onSuccess(cached));
                return;
            }
        } else {
            Log.d("AI_AUDIT", "[AI_AUDIT] FEATURE: Translation - DEVELOPMENT_MODE ACTIVE! Bypassing cache to execute Gemini API directly.");
        }

        // 2. Report loading
        mainHandler.post(callback::onLoading);

        // 3. Perform network call in background thread with sanitized text
        executorService.execute(() -> {
            try {
                String translatedText = geminiClient.translateToTamil(sanitizedSms);
                if (!TextUtils.isEmpty(translatedText)) {
                    if (!DEVELOPMENT_MODE) {
                        cache.put(sms, translatedText);
                    }
                    Log.d("AI_AUDIT", "[AI_AUDIT] FEATURE: Translation - Final text displayed in UI:\n" + translatedText);
                    mainHandler.post(() -> callback.onSuccess(translatedText));
                    return;
                }
            } catch (GeminiClient.QuotaExceededException qee) {
                Log.e(TAG, "Gemini API HTTP 429 rate limit reached during translation: " + qee.getMessage());
                mainHandler.post(() -> callback.onError("Gemini API quota exceeded. Please try again later."));
                return;
            } catch (Exception e) {
                Log.e(TAG, "Gemini API translation error", e);
                mainHandler.post(() -> callback.onError("Gemini translation failed: " + e.getMessage()));
                return;
            }

            mainHandler.post(() -> callback.onError("Empty translation response from Gemini API"));
        });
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
                    Log.d("AI_AUDIT", "[AI_AUDIT] FEATURE: Explanation - Final text displayed in UI:\n" + explainedText);
                    mainHandler.post(() -> callback.onSuccess(explainedText));
                    return;
                }
            } catch (GeminiClient.QuotaExceededException qee) {
                Log.e(TAG, "Gemini API HTTP 429 rate limit reached during explanation: " + qee.getMessage());
                mainHandler.post(() -> callback.onError("Gemini API quota exceeded. Please try again later."));
                return;
            } catch (Exception e) {
                Log.e(TAG, "Error explaining SMS in Tamil via Gemini API", e);
                mainHandler.post(() -> callback.onError("Gemini explanation failed: " + e.getMessage()));
                return;
            }

            mainHandler.post(() -> callback.onError("Empty explanation response from Gemini API"));
        });
    }

    // Future extension point
    public void classifyMessage(String sms, TranslationCallback callback) {
        if (callback != null) {
            mainHandler.post(() -> callback.onError("Classification functionality not implemented yet"));
        }
    }
}
