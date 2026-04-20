package com.example.order_service.domain.model.order;

import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class IdempotencyRecord {

    private IdempotencyKey idempotencyKey;
    private OrderId orderId;
    private String status;
    private String responseBody;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private LocalDateTime processingStartedAt;

    private IdempotencyRecord() {}

    public static IdempotencyRecord create(IdempotencyKey idempotencyKey, OrderId orderId,
                                           String status, LocalDateTime expiresAt) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.idempotencyKey = idempotencyKey;
        record.orderId = orderId;
        record.status = status;
        record.expiresAt = expiresAt;
        if ("PROCESSING".equals(status)) {
            record.processingStartedAt = LocalDateTime.now();
        }
        record.createdAt = LocalDateTime.now();
        return record;
    }

    public static IdempotencyRecord reconstitute(IdempotencyKey idempotencyKey, OrderId orderId,
                                                 String status, String responseBody,
                                                 LocalDateTime createdAt, LocalDateTime expiresAt,
                                                 LocalDateTime processingStartedAt) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.idempotencyKey = idempotencyKey;
        record.orderId = orderId;
        record.status = status;
        record.responseBody = responseBody;
        record.createdAt = createdAt;
        record.expiresAt = expiresAt;
        record.processingStartedAt = processingStartedAt;
        return record;
    }

    public void markCompleted(OrderId orderId) {
        this.orderId = orderId;
        this.status = "COMPLETED";
        this.processingStartedAt = null;
    }

    public void markFailed(String reason) {
        this.status = "FAILED";
        this.responseBody = reason;
        this.processingStartedAt = null;
    }

    public void updateStatus(OrderId orderId, String status, String responseBody) {
        this.orderId = orderId;
        this.status = status;
        this.responseBody = responseBody;
        if (!"PROCESSING".equals(status)) {
            this.processingStartedAt = null;
        }
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    // Convenience getter for infrastructure
    public String getIdempotencyKeyValue() {
        return idempotencyKey != null ? idempotencyKey.getValue() : null;
    }

    public Long getOrderIdValue() {
        return orderId != null ? orderId.getValue() : null;
    }
}
