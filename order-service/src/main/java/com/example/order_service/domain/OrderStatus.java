package com.example.order_service.domain;

public enum OrderStatus {
    PENDING,           // Order created, waiting for processing
    INVENTORY_RESERVED,// Inventory successfully reserved
    PAYMENT_PENDING,   // Waiting for payment
    PAYMENT_COMPLETED, // Payment successful
    CONFIRMED,         // Order confirmed
    SHIPPED,           // Order shipped
    DELIVERED,         // Order delivered
    CANCELLED,         // Order cancelled
    FAILED             // Order failed (saga compensation)
}
