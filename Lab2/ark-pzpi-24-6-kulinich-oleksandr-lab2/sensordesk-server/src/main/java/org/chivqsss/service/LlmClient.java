package org.chivqsss.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.chivqsss.config.AppProperties;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Клієнт OpenAI-сумісного LLM API для генерації чернетки плану діагностики.
 * Якщо URL не налаштований або сервіс недоступний, повертає порожній результат (fallback).
 */
@Component
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private final AppProperties properties;
    private final RestClient restClient;

    public LlmClient(AppProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.create();
    }

    public Optional<String> complete(String systemPrompt, String userPrompt) {
        AppProperties.Llm llm = properties.llm();
        if (llm == null || llm.url() == null || llm.url().isBlank()) {
            return Optional.empty();
        }
        try {
            Map<String, Object> body = Map.of(
                    "model", llm.model(),
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", userPrompt)));
            JsonNode response = restClient.post()
                    .uri(llm.url())
                    .header("Authorization", "Bearer " + (llm.apiKey() == null ? "" : llm.apiKey()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null) {
                return Optional.empty();
            }
            String content = response.path("choices").path(0).path("message").path("content").asText(null);
            return content == null || content.isBlank() ? Optional.empty() : Optional.of(content);
        } catch (RuntimeException ex) {
            log.warn("LLM недоступний, використовується детермінована чернетка: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
