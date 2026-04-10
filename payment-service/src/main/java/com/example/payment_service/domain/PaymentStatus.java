package com.example.payment_service.domain;

public enum PaymentStatus {
    PENDING,
    PAID,
    FAILED,
    CANCELLED,
    REFUNDED,
    REFUND_REQUESTED
}
