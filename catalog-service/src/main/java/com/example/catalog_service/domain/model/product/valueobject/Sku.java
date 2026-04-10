package com.example.catalog_service.domain.model.product.valueobject;

import java.util.Objects;

public record Sku(String value) {
    public Sku {
        Objects.requireNonNull(value, "SKU cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("SKU cannot be blank");
        }
    }

    public static Sku of(String value) {
        return new Sku(value);
    }
}
