package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class ReturnRequestId {

    Long value;

    private ReturnRequestId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("ReturnRequestId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("ReturnRequestId must be positive");
        }
        this.value = value;
    }

    public static ReturnRequestId of(Long value) {
        return new ReturnRequestId(value);
    }
}
