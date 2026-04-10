package com.example.recommendation_service.kafka;

import com.example.recommendation_service.service.RecommendationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes order-events from Kafka.
 * ORDER_PLACED events are decomposed into per-item PURCHASE activity records
 * so the recommendation engine has a rich history to work from.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ActivityEventConsumer {

    private final RecommendationService recommendationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order-events", groupId = "recommendation-service-group")
    public void handleOrderEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.path("eventType").asText();

            if ("ORDER_PLACED".equals(eventType)) {
                Long userId = node.path("userId").asLong();
                JsonNode items = node.path("items");

                if (items.isArray()) {
                    for (JsonNode item : items) {
                        Long productId   = item.path("productId").asLong();
                        String productName = item.path("productName").asText("Unknown Product");

                        recommendationService.recordActivity(userId, "PURCHASE", productId, productName, null);
                        log.debug("Recorded PURCHASE activity userId={} productId={} productName={}",
                                  userId, productId, productName);
                    }
                    log.info("Processed ORDER_PLACED for userId={}, {} item(s) recorded", userId, items.size());
                }
            } else {
                log.debug("Ignored order event type: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Failed to process order event for recommendations: {}", e.getMessage(), e);
        }
    }
}
