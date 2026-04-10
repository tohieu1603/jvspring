package com.example.catalog_service.domain.model.product.valueobject;

public record Quantity(int value) {
    public Quantity {
        if (value < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
    }

    public static Quantity of(int value) {
        return new Quantity(value);
    }

    public static Quantity zero() {
        return new Quantity(0);
    }

    public Quantity add(int delta) {
        return new Quantity(this.value + delta);
    }

    public Quantity subtract(int delta) {
        int newVal = this.value - delta;
        if (newVal < 0) {
            throw new IllegalArgumentException("Insufficient quantity");
        }
        return new Quantity(newVal);
    }

    public boolean isZero() {
        return value == 0;
    }

    public boolean isLowStock(int threshold) {
        return value > 0 && value <= threshold;
    }
}
