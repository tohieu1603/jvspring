package com.example.payment_service.infrastructure.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

/** Published to Kafka topic 'payment-events' when payment is confirmed. */
@Data
@Builder
public class PaymentCompletedEvent {
    private String eventType;   // "PAYMENT_COMPLETED"
    private String eventId;
    private Instant occurredAt;
    private Long paymentId;
    private String orderId;
    private Long userId;
    private BigDecimal amount;
    private String currency;
    private String transactionId;

    public static PaymentCompletedEvent of(Long paymentId, String orderId, Long userId,
                                            BigDecimal amount, String currency, String transactionId) {
        return PaymentCompletedEvent.builder()
                .eventType("PAYMENT_COMPLETED")
                .eventId(UUID.randomUUID().toString())
                .occurredAt(Instant.now())
                .paymentId(paymentId)
                .orderId(orderId)
                .userId(userId)
                .amount(amount)
                .currency(currency)
                .transactionId(transactionId)
                .build();
    }
}
