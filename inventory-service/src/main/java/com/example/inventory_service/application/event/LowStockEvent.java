package com.example.inventory_service.application.event;

import java.time.Instant;

import lombok.Builder;
import lombok.Value;

/**
 * Event emitted when available stock for a product falls at or below minStockLevel.
 * Consumers can use this to trigger replenishment workflows or notifications.
 */
@Value
@Builder
public class LowStockEvent {

    /** Product whose stock has dropped to a low level. */
    Long productId;

    String sku;

    /** Current available quantity (quantity - reservedQuantity). */
    int availableQuantity;

    /** The configured threshold that was breached. */
    int minStockLevel;

    Instant occurredAt;
}
