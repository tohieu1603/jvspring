package com.example.order_service.infrastructure.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

/** Published to Kafka topic 'order-events' when a return is completed. */
@Data
@Builder
public class OrderReturnedEvent {
    private String eventType;   // "ORDER_RETURNED"
    private String eventId;
    private Instant occurredAt;
    private Long orderId;
    private Long userId;
    private Long returnRequestId;
    private BigDecimal refundAmount;

    public static OrderReturnedEvent of(Long orderId, Long userId,
                                        Long returnRequestId, BigDecimal refundAmount) {
        return OrderReturnedEvent.builder()
                .eventType("ORDER_RETURNED")
                .eventId(UUID.randomUUID().toString())
                .occurredAt(Instant.now())
                .orderId(orderId)
                .userId(userId)
                .returnRequestId(returnRequestId)
                .refundAmount(refundAmount)
                .build();
    }
}
