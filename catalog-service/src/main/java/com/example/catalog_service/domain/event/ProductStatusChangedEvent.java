package com.example.catalog_service.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event fired when a product's status changes (e.g. DRAFT -> ACTIVE, ACTIVE -> INACTIVE).
 * Allows downstream services to react to lifecycle transitions.
 */
public record ProductStatusChangedEvent(
    String eventId,
    Instant occurredOn,
    Long productId,
    String oldStatus,
    String newStatus,
    Long changedBy
) implements DomainEvent {

    public static ProductStatusChangedEvent of(Long productId, String oldStatus, String newStatus, Long changedBy) {
        return new ProductStatusChangedEvent(
            UUID.randomUUID().toString(),
            Instant.now(),
            productId,
            oldStatus,
            newStatus,
            changedBy
        );
    }

    @Override
    public String eventType() {
        return "PRODUCT_STATUS_CHANGED";
    }
}
