package com.example.catalog_service.domain.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Domain event fired when a product is soft-deleted.
 * Carries the list of variant IDs that were also soft-deleted along with the product.
 */
public record ProductDeletedEvent(
    String eventId,
    Instant occurredOn,
    Long productId,
    List<Long> variantIds,
    Long deletedBy
) implements DomainEvent {

    public static ProductDeletedEvent of(Long productId, List<Long> variantIds, Long deletedBy) {
        return new ProductDeletedEvent(
            UUID.randomUUID().toString(),
            Instant.now(),
            productId,
            variantIds,
            deletedBy
        );
    }

    @Override
    public String eventType() {
        return "PRODUCT_DELETED";
    }
}
