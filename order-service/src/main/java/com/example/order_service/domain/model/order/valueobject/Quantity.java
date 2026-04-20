package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class Quantity {

    Integer value;

    private Quantity(Integer value) {
        if (value == null) {
            throw new IllegalArgumentException("Quantity cannot be null");
        }
        if (value < 1 || value > 999) {
            throw new IllegalArgumentException("Quantity must be between 1 and 999");
        }
        this.value = value;
    }

    public static Quantity of(Integer value) {
        return new Quantity(value);
    }

    public Money multiply(Money unitPrice) {
        return unitPrice.multiply(this.value);
    }
}
