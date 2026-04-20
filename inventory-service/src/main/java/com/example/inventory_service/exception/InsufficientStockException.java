package com.example.inventory_service.exception;

import com.microservices.common.exception.BusinessException;
import com.microservices.common.exception.ErrorCode;

public class InsufficientStockException extends BusinessException {
    public InsufficientStockException(Long productId, int available, int requested) {
        super(ErrorCode.INSUFFICIENT_STOCK,
            String.format("Insufficient stock for product %d: available=%d, requested=%d",
                productId, available, requested));
    }

    public InsufficientStockException(String message) {
        super(ErrorCode.INSUFFICIENT_STOCK, message);
    }
}
