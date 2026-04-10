package com.example.catalog_service.domain.model.product.valueobject;

public enum ProductStatus {
    DRAFT,
    ACTIVE,
    INACTIVE,
    DELETED;

    public static ProductStatus fromString(String status) {
        if (status == null) return ACTIVE;
        return switch (status.toUpperCase()) {
            case "DRAFT" -> DRAFT;
            case "INACTIVE" -> INACTIVE;
            case "DELETED" -> DELETED;
            default -> ACTIVE;
        };
    }

    public boolean isActive() {
        return this == ACTIVE;
    }

    public boolean canSell() {
        return this == ACTIVE;
    }

    public boolean isDeleted() {
        return this == DELETED;
    }
}
