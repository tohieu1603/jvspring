package com.example.product_service.domain.event;

import java.time.Instant;
import java.util.UUID;

public record ProductUpdatedEvent(
    String eventId,
    Instant occurredOn,
    Long productId,
    String name,
    Long updatedBy
) implements DomainEvent {

    public static ProductUpdatedEvent of(Long productId, String name, Long updatedBy) {
        return new ProductUpdatedEvent(
            UUID.randomUUID().toString(),
            Instant.now(),
            productId,
            name,
            updatedBy
        );
    }

    @Override
    public String eventType() {
        return "PRODUCT_UPDATED";
    }
}
