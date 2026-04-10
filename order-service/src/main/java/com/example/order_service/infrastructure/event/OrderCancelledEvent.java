package com.example.order_service.infrastructure.event;

import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

/** Published to Kafka topic 'order-events' when an order is cancelled. */
@Data
@Builder
public class OrderCancelledEvent {
    private String eventType;   // "ORDER_CANCELLED"
    private String eventId;
    private Instant occurredAt;
    private Long orderId;
    private Long userId;

    public static OrderCancelledEvent of(Long orderId, Long userId) {
        return OrderCancelledEvent.builder()
                .eventType("ORDER_CANCELLED")
                .eventId(UUID.randomUUID().toString())
                .occurredAt(Instant.now())
                .orderId(orderId)
                .userId(userId)
                .build();
    }
}
