package com.example.cart_service.infrastructure.kafka;

import com.example.cart_service.infrastructure.persistence.CartItemRepository;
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
 *   <li>PRODUCT_DELETED             — removes all cart items referencing the deleted product</li>
 *   <li>PRODUCT_STATUS_CHANGED (INACTIVE/DELETED newStatus) — same cleanup</li>
 * </ul>
 *
 * <p>This prevents stale/unavailable products from remaining in user carts.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProductEventConsumer {

    private static final String EVENT_PRODUCT_DELETED        = "PRODUCT_DELETED";
    private static final String EVENT_PRODUCT_STATUS_CHANGED = "PRODUCT_STATUS_CHANGED";

    private final CartItemRepository cartItemRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "catalog-events", groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void handleCatalogEvent(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            String eventType = root.path("eventType").asText();

            switch (eventType) {
                case EVENT_PRODUCT_DELETED -> handleProductDeleted(root);
                case EVENT_PRODUCT_STATUS_CHANGED -> handleProductStatusChanged(root);
                default -> log.debug("Ignoring catalog event type '{}' in cart-service", eventType);
            }

        } catch (Exception e) {
            log.error("Failed to process catalog event in cart-service: {}", e.getMessage(), e);
            // Do not rethrow — prevents consumer thread from stalling on a bad message
        }
    }

    /**
     * Removes all cart items for the deleted product across all users.
     */
    private void handleProductDeleted(JsonNode root) {
        Long productId = root.path("productId").asLong(0);
        if (productId == 0) {
            log.warn("PRODUCT_DELETED event missing productId, skipping");
            return;
        }

        int deleted = removeCartItemsByProductId(productId);
        log.info("PRODUCT_DELETED: removed {} cart item(s) for productId={}", deleted, productId);
    }

    /**
     * Removes cart items when a product transitions to INACTIVE or DELETED status.
     */
    private void handleProductStatusChanged(JsonNode root) {
        String newStatus = root.path("newStatus").asText();
        if (!"INACTIVE".equalsIgnoreCase(newStatus) && !"DELETED".equalsIgnoreCase(newStatus)) {
            log.debug("PRODUCT_STATUS_CHANGED to '{}' — no cart cleanup needed", newStatus);
            return;
        }

        Long productId = root.path("productId").asLong(0);
        if (productId == 0) {
            log.warn("PRODUCT_STATUS_CHANGED event missing productId, skipping");
            return;
        }

        int deleted = removeCartItemsByProductId(productId);
        log.info("PRODUCT_STATUS_CHANGED to {}: removed {} cart item(s) for productId={}",
                newStatus, deleted, productId);
    }

    /**
     * Bulk-deletes all cart items referencing the given product and returns the count removed.
     */
    private int removeCartItemsByProductId(Long productId) {
        return cartItemRepository.deleteByProductId(productId);
    }
}
