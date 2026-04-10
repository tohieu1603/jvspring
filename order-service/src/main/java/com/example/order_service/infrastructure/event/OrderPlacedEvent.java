package com.example.order_service.infrastructure.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

/** Published to Kafka topic 'order-events' when an order is successfully placed. */
@Data
@Builder
public class OrderPlacedEvent {
    private String eventType;      // "ORDER_PLACED"
    private String eventId;
    private Instant occurredAt;
    private Long orderId;
    private Long userId;
    private BigDecimal totalAmount;
    private String shippingAddress;
    private List<OrderItemData> items;

    @Data
    @Builder
    public static class OrderItemData {
        private Long productId;
        private String productName;
        private int quantity;
        private BigDecimal unitPrice;
    }

    public static OrderPlacedEvent of(Long orderId, Long userId, BigDecimal totalAmount,
                                       String shippingAddress, List<OrderItemData> items) {
        return OrderPlacedEvent.builder()
                .eventType("ORDER_PLACED")
                .eventId(UUID.randomUUID().toString())
                .occurredAt(Instant.now())
                .orderId(orderId)
                .userId(userId)
                .totalAmount(totalAmount)
                .shippingAddress(shippingAddress)
                .items(items)
                .build();
    }
}
