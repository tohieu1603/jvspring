package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class RecipientName {

    String value;

    private RecipientName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("RecipientName cannot be null or blank");
        }
        if (value.length() > 120) {
            throw new IllegalArgumentException("RecipientName must not exceed 120 characters");
        }
        this.value = value;
    }

    public static RecipientName of(String value) {
        return new RecipientName(value);
    }
}
