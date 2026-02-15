package com.example.product_service.domain.model.product.valueobject;

public enum ProductStatus {
    DRAFT,
    ACTIVE,
    INACTIVE;

    public static ProductStatus fromString(String status) {
        if (status == null) return ACTIVE;
        return switch (status.toUpperCase()) {
            case "DRAFT" -> DRAFT;
            case "INACTIVE" -> INACTIVE;
            default -> ACTIVE;
        };
    }

    public boolean isActive() {
        return this == ACTIVE;
    }

    public boolean canSell() {
        return this == ACTIVE;
    }
}
