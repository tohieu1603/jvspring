package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class UserId {

    Long value;

    private UserId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("UserId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("UserId must be positive");
        }
        this.value = value;
    }

    public static UserId of(Long value) {
        return new UserId(value);
    }
}
