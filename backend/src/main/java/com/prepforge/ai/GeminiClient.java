package com.prepforge.ai;

import com.prepforge.common.Values;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/**
 * Small wrapper around the Gemini generateContent REST API. Every caller has a
 * rule-based fallback, so the app keeps working without a key or when the quota
 * runs out.
 */
@Component
public class GeminiClient {
    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final JsonMapper json = JsonMapper.builder().build();
    private final RestClient http;
    private final String key;
    private final String model;

    public GeminiClient(@Value("${app.gemini.key}") String key, @Value("${app.gemini.model}") String model) {
        this.key = key.trim();
        this.model = model.trim();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.http = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com/v1beta")
                .requestFactory(factory)
                .build();
    }

    public boolean enabled() {
        return !key.isEmpty();
    }

    /** Sends a prompt that asks for a JSON object. Empty when AI is off or the call fails. */
    public Optional<Map<String, Object>> generateJson(String prompt) {
        if (!enabled()) {
            return Optional.empty();
        }
        try {
            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of("responseMimeType", "application/json"));
            String response = http.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", key)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json.writeValueAsString(body))
                    .retrieve()
                    .body(String.class);

            Map<String, Object> root = Values.asMap(json.readValue(response, Map.class));
            Map<String, Object> candidate = Values.asMap(Values.asList(root.get("candidates")).stream().findFirst().orElse(null));
            StringBuilder text = new StringBuilder();
            for (Object item : Values.asList(Values.asMap(candidate.get("content")).get("parts"))) {
                Map<String, Object> part = Values.asMap(item);
                if (part.get("text") != null && !Boolean.TRUE.equals(part.get("thought"))) {
                    text.append(part.get("text"));
                }
            }
            if (text.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(Values.asMap(json.readValue(text.toString(), Map.class)));
        } catch (RuntimeException e) {
            log.warn("Gemini request failed, using rule-based fallback: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
