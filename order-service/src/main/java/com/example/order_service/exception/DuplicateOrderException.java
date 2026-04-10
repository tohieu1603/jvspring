package com.example.order_service.exception;

import com.microservices.common.exception.ErrorCode;

import com.microservices.common.exception.BusinessException;

public class DuplicateOrderException extends BusinessException {
    private final Long existingOrderId;

    public DuplicateOrderException(String idempotencyKey, Long existingOrderId) {
        super(ErrorCode.RESOURCE_ALREADY_EXISTS,
              "Order with idempotency key already exists: " + idempotencyKey);
        this.existingOrderId = existingOrderId;
    }

    public Long getExistingOrderId() {
        return existingOrderId;
    }
}
