package com.example.review_service.kafka;

import com.example.review_service.repository.ReviewRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consumes product lifecycle events from Kafka topic "catalog-events".
 *
 * <p>Handles:
 * <ul>
 *   <li>PRODUCT_DELETED — hides (deactivates) all reviews for the deleted product</li>
 *   <li>PRODUCT_STATUS_CHANGED (INACTIVE/DELETED newStatus) — same cleanup</li>
 * </ul>
 *
 * <p>Reviews are set to HIDDEN status rather than deleted so audit history is preserved.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProductEventConsumer {

    private static final String EVENT_PRODUCT_DELETED        = "PRODUCT_DELETED";
    private static final String EVENT_PRODUCT_STATUS_CHANGED = "PRODUCT_STATUS_CHANGED";

    private final ReviewRepository reviewRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "catalog-events", groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void handleCatalogEvent(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            String eventType = root.path("eventType").asText();

            switch (eventType) {
                case EVENT_PRODUCT_DELETED        -> handleProductDeleted(root);
                case EVENT_PRODUCT_STATUS_CHANGED -> handleProductStatusChanged(root);
                default -> log.debug("Ignoring catalog event type '{}' in review-service", eventType);
            }

        } catch (Exception e) {
            log.error("Failed to process catalog event in review-service: {}", e.getMessage(), e);
            // Do not rethrow — prevents consumer thread from stalling on a bad message
        }
    }

    /**
     * Hides all reviews for the deleted product.
     * ReviewRepository.deactivateReviewsByProductId() issues a bulk UPDATE to HIDDEN status.
     * productId is stored as String in review-service; catalog publishes it as a Long — convert.
     */
    private void handleProductDeleted(JsonNode root) {
        long rawId = root.path("productId").asLong(0);
        if (rawId == 0) {
            log.warn("PRODUCT_DELETED event missing productId, skipping");
            return;
        }
        String productId = String.valueOf(rawId);
        int updated = reviewRepository.deactivateReviewsByProductId(productId);
        log.info("PRODUCT_DELETED: hid {} review(s) for productId={}", updated, productId);
    }

    /**
     * Hides reviews when a product transitions to INACTIVE or DELETED status.
     */
    private void handleProductStatusChanged(JsonNode root) {
        String newStatus = root.path("newStatus").asText();
        if (!"INACTIVE".equalsIgnoreCase(newStatus) && !"DELETED".equalsIgnoreCase(newStatus)) {
            log.debug("PRODUCT_STATUS_CHANGED to '{}' — no review deactivation needed", newStatus);
            return;
        }

        long rawId = root.path("productId").asLong(0);
        if (rawId == 0) {
            log.warn("PRODUCT_STATUS_CHANGED event missing productId, skipping");
            return;
        }
        String productId = String.valueOf(rawId);
        int updated = reviewRepository.deactivateReviewsByProductId(productId);
        log.info("PRODUCT_STATUS_CHANGED to {}: hid {} review(s) for productId={}",
                newStatus, updated, productId);
    }
}
