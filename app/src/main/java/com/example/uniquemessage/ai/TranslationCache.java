package com.example.uniquemessage.ai;

import android.content.Context;
import android.text.TextUtils;

import com.example.uniquemessage.data.SmsRepository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TranslationCache {
    private static volatile TranslationCache INSTANCE;
    private final Map<String, String> memoryCache = new ConcurrentHashMap<>();
    private final SmsRepository repository;

    private TranslationCache(Context context) {
        this.repository = new SmsRepository(context.getApplicationContext());
    }

    public static TranslationCache getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (TranslationCache.class) {
                if (INSTANCE == null) {
                    INSTANCE = new TranslationCache(context);
                }
            }
        }
        return INSTANCE;
    }

    public String get(String smsText) {
        if (TranslationService.DEVELOPMENT_MODE || TextUtils.isEmpty(smsText)) return null;

        // 1. Check in-memory cache
        if (memoryCache.containsKey(smsText)) {
            return memoryCache.get(smsText);
        }

        // 2. Check Database cache
        try {
            String dbCached = repository.getCachedTranslation(smsText);
            if (!TextUtils.isEmpty(dbCached)) {
                memoryCache.put(smsText, dbCached);
                return dbCached;
            }
        } catch (Exception ignored) {}

        return null;
    }

    public void put(String smsText, String translatedTamilText) {
        if (TextUtils.isEmpty(smsText) || TextUtils.isEmpty(translatedTamilText)) return;
        memoryCache.put(smsText, translatedTamilText);
    }
}
