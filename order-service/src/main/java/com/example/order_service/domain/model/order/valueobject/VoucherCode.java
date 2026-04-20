package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class VoucherCode {

    String value;

    private VoucherCode(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("VoucherCode cannot be null or blank");
        }
        if (value.length() > 64) {
            throw new IllegalArgumentException("VoucherCode must not exceed 64 characters");
        }
        this.value = value;
    }

    public static VoucherCode of(String value) {
        return new VoucherCode(value);
    }

    public static VoucherCode ofNullable(String value) {
        if (value == null || value.isBlank()) return null;
        return new VoucherCode(value);
    }
}
