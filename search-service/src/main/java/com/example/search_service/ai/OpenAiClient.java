package com.example.search_service.ai;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import lombok.extern.slf4j.Slf4j;

/**
 * Thin wrapper around the OpenAI REST API.
 * Uses RestTemplate — no Spring AI dependency.
 */
@Component
@Slf4j
public class OpenAiClient {

    private final RestTemplate restTemplate;

    @Value("${openai.api-key}")
    private String apiKey;

    @Value("${openai.model}")
    private String model;

    @Value("${openai.embedding-model}")
    private String embeddingModel;

    @Value("${openai.base-url}")
    private String baseUrl;

    public OpenAiClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Calls POST /v1/embeddings and returns the embedding vector for the given text.
     *
     * @param text input to embed
     * @return list of doubles representing the embedding vector, or empty list on error
     */
    @SuppressWarnings("unchecked")
    public List<Double> getEmbedding(String text) {
        try {
            Map<String, Object> body = Map.of(
                    "model", embeddingModel,
                    "input", text
            );

            Map<String, Object> response = restTemplate.postForObject(
                    baseUrl + "/embeddings",
                    buildEntity(body),
                    Map.class
            );

            if (response == null) {
                log.warn("OpenAI embeddings returned null response");
                return List.of();
            }

            List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
            if (data == null || data.isEmpty()) {
                return List.of();
            }

            return (List<Double>) data.get(0).get("embedding");

        } catch (Exception e) {
            log.error("OpenAI embedding call failed: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Calls POST /v1/chat/completions with a simple system + user message pair.
     *
     * @param systemPrompt instructions for the model
     * @param userMessage  the user's input
     * @return model reply text, or null on error
     */
    @SuppressWarnings("unchecked")
    public String chat(String systemPrompt, String userMessage) {
        try {
            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", userMessage)
                    ),
                    "temperature", 0.2,
                    "max_tokens", 256
            );

            Map<String, Object> response = restTemplate.postForObject(
                    baseUrl + "/chat/completions",
                    buildEntity(body),
                    Map.class
            );

            if (response == null) {
                log.warn("OpenAI chat returned null response");
                return null;
            }

            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices == null || choices.isEmpty()) {
                return null;
            }

            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            return message != null ? (String) message.get("content") : null;

        } catch (Exception e) {
            log.error("OpenAI chat call failed: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Vision: sends a base64 image to the model and asks it to describe the product.
     * Uses the chat/completions endpoint with image_url content type.
     *
     * @param base64Image base64-encoded image data
     * @param mimeType    e.g. "image/jpeg", "image/png"
     * @param prompt      instructions for the model
     * @return model reply text, or null on error
     */
    @SuppressWarnings("unchecked")
    public String chatWithImage(String base64Image, String mimeType, String prompt) {
        try {
            String dataUri = "data:" + mimeType + ";base64," + base64Image;

            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", prompt),
                            Map.of("role", "user", "content", List.of(
                                    Map.of("type", "image_url",
                                            "image_url", Map.of("url", dataUri)),
                                    Map.of("type", "text",
                                            "text", "Mô tả sản phẩm trong ảnh này để tìm kiếm.")
                            ))
                    ),
                    "temperature", 0.2,
                    "max_tokens", 300
            );

            Map<String, Object> response = restTemplate.postForObject(
                    baseUrl + "/chat/completions",
                    buildEntity(body),
                    Map.class
            );

            if (response == null) {
                log.warn("OpenAI vision returned null response");
                return null;
            }

            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices == null || choices.isEmpty()) return null;

            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            return message != null ? (String) message.get("content") : null;

        } catch (Exception e) {
            log.error("OpenAI vision call failed: {}", e.getMessage());
            return null;
        }
    }

    // ---------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------

    private HttpEntity<Map<String, Object>> buildEntity(Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        return new HttpEntity<>(body, headers);
    }
}
