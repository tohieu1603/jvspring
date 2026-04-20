package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class OrderId {

    Long value;

    private OrderId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("OrderId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("OrderId must be positive");
        }
        this.value = value;
    }

    public static OrderId of(Long value) {
        return new OrderId(value);
    }
}
