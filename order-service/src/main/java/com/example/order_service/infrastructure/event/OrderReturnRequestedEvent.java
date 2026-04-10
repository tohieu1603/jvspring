package com.example.order_service.infrastructure.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

/** Published to Kafka topic 'order-events' when a return is requested. */
@Data
@Builder
public class OrderReturnRequestedEvent {
    private String eventType;   // "ORDER_RETURN_REQUESTED"
    private String eventId;
    private Instant occurredAt;
    private Long orderId;
    private Long userId;
    private Long returnRequestId;
    private BigDecimal refundAmount;
    private String reason;

    public static OrderReturnRequestedEvent of(Long orderId, Long userId,
                                               Long returnRequestId, BigDecimal refundAmount,
                                               String reason) {
        return OrderReturnRequestedEvent.builder()
                .eventType("ORDER_RETURN_REQUESTED")
                .eventId(UUID.randomUUID().toString())
                .occurredAt(Instant.now())
                .orderId(orderId)
                .userId(userId)
                .returnRequestId(returnRequestId)
                .refundAmount(refundAmount)
                .reason(reason)
                .build();
    }
}
