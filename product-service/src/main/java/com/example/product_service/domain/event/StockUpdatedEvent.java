package com.example.product_service.domain.event;

import java.time.Instant;
import java.util.UUID;

public record StockUpdatedEvent(
    String eventId,
    Instant occurredOn,
    Long variantId,
    String sku,
    int oldQty,
    int newQty,
    int delta
) implements DomainEvent {

    public static StockUpdatedEvent of(Long variantId, String sku, int oldQty, int newQty) {
        return new StockUpdatedEvent(
            UUID.randomUUID().toString(),
            Instant.now(),
            variantId,
            sku,
            oldQty,
            newQty,
            newQty - oldQty
        );
    }

    @Override
    public String eventType() {
        return "STOCK_UPDATED";
    }

    public boolean isOutOfStock() {
        return newQty == 0;
    }

    public boolean isBackInStock() {
        return oldQty == 0 && newQty > 0;
    }
}
