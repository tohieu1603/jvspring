package com.example.order_service.exception;

import com.microservices.common.exception.ErrorCode;

import com.microservices.common.exception.BusinessException;

public class EmptyCartException extends BusinessException {
    public EmptyCartException() {
        super(ErrorCode.INVALID_REQUEST, "Cannot create order from empty cart");
    }
}
