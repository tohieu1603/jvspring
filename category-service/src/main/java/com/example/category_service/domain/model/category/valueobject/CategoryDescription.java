package com.example.category_service.domain.model.category.valueobject;

import lombok.EqualsAndHashCode;
import lombok.Getter;

@Getter
@EqualsAndHashCode
public class CategoryDescription {
    private final String value;

    private CategoryDescription(String value) {
        if (value != null && value.length() > 500) {
            throw new IllegalArgumentException("Description cannot exceed 500 characters");
        }
        this.value = value != null ? value.trim() : null;
    }

    public static CategoryDescription of(String value) {
        return new CategoryDescription(value);
    }

    public static CategoryDescription empty() {
        return new CategoryDescription(null);
    }

    @Override
    public String toString() {
        return value != null ? value : "";
    }
}
