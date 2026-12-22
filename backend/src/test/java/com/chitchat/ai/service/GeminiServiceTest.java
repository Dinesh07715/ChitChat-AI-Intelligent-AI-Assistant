package com.chitchat.ai.service;

import com.chitchat.ai.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeminiServiceTest {
    @Test
    void reportsMissingApiKeyAsServiceUnavailable() {
        GeminiService service = new GeminiService("", "gemini-3.8-flash");

        ApiException exception = assertThrows(ApiException.class,
                () -> service.generate("user-1", "system", "prompt"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
    }
}
