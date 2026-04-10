package com.example.order_service.exception;

import com.microservices.common.exception.ErrorCode;

import com.microservices.common.exception.BusinessException;

public class InsufficientStockException extends BusinessException {
    public InsufficientStockException(Long productId) {
        super(ErrorCode.INSUFFICIENT_STOCK, "Insufficient stock for product: " + productId);
    }
}
