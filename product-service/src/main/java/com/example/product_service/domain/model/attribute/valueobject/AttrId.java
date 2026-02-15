package com.example.product_service.domain.model.attribute.valueobject;

import java.util.Objects;

public record AttrId(Long value) {
    public AttrId {
        Objects.requireNonNull(value, "AttrId cannot be null");
    }

    public static AttrId of(Long value) {
        return new AttrId(value);
    }
}
