package com.example.wishlist_service.kafka;

import com.example.wishlist_service.repository.WishlistRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes product lifecycle events from Kafka topic "catalog-events".
 *
 * <p>Handles:
 * <ul>
 *   <li>PRODUCT_DELETED             — removes all wishlist entries for the deleted product</li>
 *   <li>PRODUCT_STATUS_CHANGED (INACTIVE/DELETED newStatus) — same cleanup</li>
 * </ul>
 *
 * <p>Keeps wishlists free of unavailable products so users aren't surprised by stale items.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProductEventConsumer {

    private static final String EVENT_PRODUCT_DELETED        = "PRODUCT_DELETED";
    private static final String EVENT_PRODUCT_STATUS_CHANGED = "PRODUCT_STATUS_CHANGED";

    private final WishlistRepository wishlistRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "catalog-events", groupId = "${spring.kafka.consumer.group-id}")
    public void handleCatalogEvent(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            String eventType = root.path("eventType").asText();

            switch (eventType) {
                case EVENT_PRODUCT_DELETED        -> handleProductDeleted(root);
                case EVENT_PRODUCT_STATUS_CHANGED -> handleProductStatusChanged(root);
                default -> log.debug("Ignoring catalog event type '{}' in wishlist-service", eventType);
            }

        } catch (Exception e) {
            log.error("Failed to process catalog event in wishlist-service: {}", e.getMessage(), e);
            // Do not rethrow — prevents consumer thread from stalling on a bad message
        }
    }

    /**
     * Removes all wishlist entries for the deleted product across all users.
     * WishlistRepository.deleteByProductId() is already @Modifying + @Transactional.
     * productId is stored as String in wishlist-service, but published as Long by catalog-service —
     * convert to String for lookup consistency.
     */
    private void handleProductDeleted(JsonNode root) {
        long rawId = root.path("productId").asLong(0);
        if (rawId == 0) {
            log.warn("PRODUCT_DELETED event missing productId, skipping");
            return;
        }
        String productId = String.valueOf(rawId);
        wishlistRepository.deleteByProductId(productId);
        log.info("PRODUCT_DELETED: removed wishlist entries for productId={}", productId);
    }

    /**
     * Removes wishlist entries when a product transitions to INACTIVE or DELETED status.
     */
    private void handleProductStatusChanged(JsonNode root) {
        String newStatus = root.path("newStatus").asText();
        if (!"INACTIVE".equalsIgnoreCase(newStatus) && !"DELETED".equalsIgnoreCase(newStatus)) {
            log.debug("PRODUCT_STATUS_CHANGED to '{}' — no wishlist cleanup needed", newStatus);
            return;
        }

        long rawId = root.path("productId").asLong(0);
        if (rawId == 0) {
            log.warn("PRODUCT_STATUS_CHANGED event missing productId, skipping");
            return;
        }
        String productId = String.valueOf(rawId);
        wishlistRepository.deleteByProductId(productId);
        log.info("PRODUCT_STATUS_CHANGED to {}: removed wishlist entries for productId={}",
                newStatus, productId);
    }
}
