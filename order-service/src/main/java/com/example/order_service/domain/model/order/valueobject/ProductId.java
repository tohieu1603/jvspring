package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class ProductId {

    Long value;

    private ProductId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("ProductId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("ProductId must be positive");
        }
        this.value = value;
    }

    public static ProductId of(Long value) {
        return new ProductId(value);
    }
}
