package com.example.product_service.domain.model.product.valueobject;

import java.util.Objects;

public record ProductId(Long value) {
    public ProductId {
        Objects.requireNonNull(value, "ProductId cannot be null");
    }

    public static ProductId of(Long value) {
        return new ProductId(value);
    }
}
