package com.example.category_service.domain.model.category.valueobject;

import lombok.EqualsAndHashCode;
import lombok.Getter;

@Getter
@EqualsAndHashCode
public class CategoryName {
    private final String value;

    private CategoryName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Category name cannot be empty");
        }
        if (value.length() > 100) {
            throw new IllegalArgumentException("Category name cannot exceed 100 characters");
        }
        this.value = value.trim();
    }

    public static CategoryName of(String value) {
        return new CategoryName(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
