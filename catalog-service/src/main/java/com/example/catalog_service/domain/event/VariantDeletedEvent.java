package com.example.catalog_service.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event fired when a variant is soft-deleted (set to INACTIVE).
 */
public record VariantDeletedEvent(
    String eventId,
    Instant occurredOn,
    Long variantId,
    Long productId,
    String sku,
    Long deletedBy
) implements DomainEvent {

    public static VariantDeletedEvent of(Long variantId, Long productId, String sku, Long deletedBy) {
        return new VariantDeletedEvent(
            UUID.randomUUID().toString(),
            Instant.now(),
            variantId,
            productId,
            sku,
            deletedBy
        );
    }

    @Override
    public String eventType() {
        return "VARIANT_DELETED";
    }
}
