package com.example.catalog_service.domain.model.product.valueobject;

import java.util.Objects;

public record Slug(String value) {
    public Slug {
        Objects.requireNonNull(value, "Slug cannot be null");
    }

    public static Slug of(String value) {
        return new Slug(value);
    }

    public static Slug generate(String name) {
        String slug = name.toLowerCase()
            .replaceAll("[^a-z0-9\\s-]", "")
            .replaceAll("\\s+", "-")
            .replaceAll("-+", "-")
            + "-" + System.currentTimeMillis();
        return new Slug(slug);
    }
}
