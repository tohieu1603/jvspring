package com.example.category_service.domain.model.category.valueobject;

import lombok.EqualsAndHashCode;
import lombok.Getter;

@Getter
@EqualsAndHashCode
public class CategoryId {
    private final Long value;

    private CategoryId(Long value) {
        if (value != null && value <= 0) {
            throw new IllegalArgumentException("Category ID must be positive");
        }
        this.value = value;
    }

    public static CategoryId of(Long value) {
        return new CategoryId(value);
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }
}
