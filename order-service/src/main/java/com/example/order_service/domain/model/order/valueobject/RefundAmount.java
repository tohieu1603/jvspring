package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

import java.math.BigDecimal;

@Value
public class RefundAmount {

    BigDecimal value;

    private RefundAmount(BigDecimal value) {
        if (value == null) {
            throw new IllegalArgumentException("RefundAmount cannot be null");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("RefundAmount must be greater than zero");
        }
        this.value = value;
    }

    public static RefundAmount of(BigDecimal value) {
        return new RefundAmount(value);
    }
}
