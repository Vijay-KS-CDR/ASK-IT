package com.example.uniquemessage;

import com.example.uniquemessage.ai.TranslationCache;
import com.example.uniquemessage.ai.TranslationService;

import org.junit.Test;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class DevelopmentModeAndAiPipelineTest {

    @Test
    public void testDevelopmentModeFlagActive() {
        assertTrue("DEVELOPMENT_MODE must be true during development", TranslationService.DEVELOPMENT_MODE);
    }
}
