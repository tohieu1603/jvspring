package com.example.catalog_service.domain.model.product.valueobject;

public enum VariantStatus {
    ACTIVE,
    INACTIVE,
    OUT_OF_STOCK;

    public static VariantStatus fromString(String status) {
        if (status == null) return ACTIVE;
        return switch (status.toUpperCase()) {
            case "INACTIVE" -> INACTIVE;
            case "OUT_OF_STOCK" -> OUT_OF_STOCK;
            default -> ACTIVE;
        };
    }

    public boolean canSell() {
        return this == ACTIVE;
    }
}
