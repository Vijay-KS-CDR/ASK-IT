package com.example.uniquemessage;

import com.example.uniquemessage.ai.GeminiClient;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class GeminiRateLimitTest {

    @Test
    public void testQuotaExceededExceptionMessage() {
        GeminiClient.QuotaExceededException exception = new GeminiClient.QuotaExceededException("Gemini API quota exceeded. Please try again later.");
        assertNotNull(exception);
        assertEquals("Gemini API quota exceeded. Please try again later.", exception.getMessage());
    }
}
