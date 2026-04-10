package com.example.catalog_service.domain.model.product.valueobject;

import java.util.Objects;

public record VariantId(Long value) {
    public VariantId {
        Objects.requireNonNull(value, "VariantId cannot be null");
    }

    public static VariantId of(Long value) {
        return new VariantId(value);
    }
}
