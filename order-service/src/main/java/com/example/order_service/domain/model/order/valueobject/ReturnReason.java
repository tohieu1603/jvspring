package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class ReturnReason {

    String value;

    private ReturnReason(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("ReturnReason cannot be null or blank");
        }
        if (value.length() > 500) {
            throw new IllegalArgumentException("ReturnReason must not exceed 500 characters");
        }
        this.value = value;
    }

    public static ReturnReason of(String value) {
        return new ReturnReason(value);
    }
}
