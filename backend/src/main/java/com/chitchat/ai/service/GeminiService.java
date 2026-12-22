package com.chitchat.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import com.chitchat.ai.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GeminiService {
    private final String apiKey;
    private final String model;
    private final RestClient restClient;
    private static final int MAX_RATE_LIMIT_BUCKETS = 10000;
    private final Map<String, Bucket> buckets = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Bucket> eldest) {
                    return size() > MAX_RATE_LIMIT_BUCKETS;
                }
            });

    public GeminiService(@Value("${app.gemini.api-key:}") String apiKey,
                         @Value("${app.gemini.model:gemini-3.8-flash}") String model) {
        this.apiKey = apiKey;
        this.model = model;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(10));
        requestFactory.setReadTimeout(Duration.ofSeconds(60));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public String generate(String userId, String systemInstruction, String prompt) {
        return generateConversation(userId, systemInstruction, List.of(new ConversationTurn("user", prompt)));
    }

    public String generateConversation(String userId, String systemInstruction, List<ConversationTurn> turns) {
        Bucket bucket = buckets.computeIfAbsent(userId, id -> Bucket.builder()
                .addLimit(Bandwidth.classic(20, Refill.greedy(20, Duration.ofMinutes(1))))
                .build());
        if (!bucket.tryConsume(1)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "AI request rate limit exceeded. Please try again shortly.");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Gemini is not configured. Set GEMINI_API_KEY.");
        }
        if (turns == null || turns.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "At least one message is required.");
        }

        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))),
                "contents", turns.stream()
                        .map(turn -> Map.of("role", turn.role(), "parts", List.of(Map.of("text", turn.text()))))
                        .toList(),
                "generationConfig", Map.of("temperature", 0.7, "maxOutputTokens", 2048));
        try {
            JsonNode response = restClient.post()
                    .uri("https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, httpResponse) -> {
                        throw new ApiException(HttpStatus.BAD_GATEWAY,
                                "Gemini rejected the request (HTTP " + httpResponse.getStatusCode().value()
                                        + "). Check the API key, model, permissions, and quota.");
                    })
                    .body(JsonNode.class);
            JsonNode text = response == null ? null
                    : response.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            if (text == null || text.isMissingNode() || text.asText().isBlank()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Gemini returned an empty response.");
            }
            return text.asText();
        } catch (ApiException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Gemini is unavailable or the request timed out.");
        }
    }

    public record ConversationTurn(String role, String text) {}
}
