package com.example.catalog_service.domain.model.attribute.valueobject;

public enum AttrType {
    SELECT,  // Predefined values
    TEXT,    // Free text
    NUMBER;  // Numeric

    public static AttrType fromString(String type) {
        if (type == null) return SELECT;
        return switch (type.toUpperCase()) {
            case "TEXT" -> TEXT;
            case "NUMBER" -> NUMBER;
            default -> SELECT;
        };
    }

    public boolean allowsFreeText() {
        return this == TEXT || this == NUMBER;
    }
}
