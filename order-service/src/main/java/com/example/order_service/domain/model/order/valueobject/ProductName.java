package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class ProductName {

    String value;

    private ProductName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("ProductName cannot be null or blank");
        }
        if (value.length() > 255) {
            throw new IllegalArgumentException("ProductName must not exceed 255 characters");
        }
        this.value = value;
    }

    public static ProductName of(String value) {
        return new ProductName(value);
    }
}
