package com.example.uniquemessage.ai;

import android.content.Context;

public class TranslationRepository {
    private static volatile TranslationRepository INSTANCE;
    private final TranslationService translationService;

    private TranslationRepository(Context context) {
        this.translationService = new TranslationService(context.getApplicationContext());
    }

    public static TranslationRepository getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (TranslationRepository.class) {
                if (INSTANCE == null) {
                    INSTANCE = new TranslationRepository(context);
                }
            }
        }
        return INSTANCE;
    }

    public void translateToTamil(String smsText, TranslationService.TranslationCallback callback) {
        translationService.translateToTamil(smsText, callback);
    }

    public void explainInTamil(String smsText, TranslationService.TranslationCallback callback) {
        translationService.explainInTamil(smsText, callback);
    }

    public void classifySms(String smsText, TranslationService.TranslationCallback callback) {
        translationService.classifyMessage(smsText, callback);
    }
}
