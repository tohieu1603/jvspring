package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class ReservationId {

    String value;

    private ReservationId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("ReservationId cannot be null or blank");
        }
        if (value.length() > 128) {
            throw new IllegalArgumentException("ReservationId must not exceed 128 characters");
        }
        this.value = value;
    }

    public static ReservationId of(String value) {
        return new ReservationId(value);
    }

    public static ReservationId ofNullable(String value) {
        if (value == null || value.isBlank()) return null;
        return new ReservationId(value);
    }
}
