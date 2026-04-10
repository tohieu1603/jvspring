package com.example.catalog_service.domain.event;

import java.time.Instant;
import java.util.UUID;

public record ProductCreatedEvent(
    String eventId,
    Instant occurredOn,
    Long productId,
    String name,
    String slug,
    Long categoryId,
    Long createdBy
) implements DomainEvent {

    public static ProductCreatedEvent of(Long productId, String name, String slug, Long catId, Long createdBy) {
        return new ProductCreatedEvent(
            UUID.randomUUID().toString(),
            Instant.now(),
            productId,
            name,
            slug,
            catId,
            createdBy
        );
    }

    @Override
    public String eventType() {
        return "PRODUCT_CREATED";
    }
}
