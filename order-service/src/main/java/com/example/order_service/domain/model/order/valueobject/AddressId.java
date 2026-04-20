package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class AddressId {

    Long value;

    private AddressId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("AddressId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("AddressId must be positive");
        }
        this.value = value;
    }

    public static AddressId of(Long value) {
        return new AddressId(value);
    }
}
