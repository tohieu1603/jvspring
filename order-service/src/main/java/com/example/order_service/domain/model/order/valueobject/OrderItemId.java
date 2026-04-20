package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class OrderItemId {

    Long value;

    private OrderItemId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("OrderItemId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("OrderItemId must be positive");
        }
        this.value = value;
    }

    public static OrderItemId of(Long value) {
        return new OrderItemId(value);
    }
}
