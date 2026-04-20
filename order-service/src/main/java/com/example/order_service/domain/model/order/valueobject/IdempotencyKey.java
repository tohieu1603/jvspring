package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class IdempotencyKey {

    String value;

    private IdempotencyKey(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("IdempotencyKey cannot be null or blank");
        }
        if (value.length() > 64) {
            throw new IllegalArgumentException("IdempotencyKey must not exceed 64 characters");
        }
        this.value = value;
    }

    public static IdempotencyKey of(String value) {
        return new IdempotencyKey(value);
    }
}
