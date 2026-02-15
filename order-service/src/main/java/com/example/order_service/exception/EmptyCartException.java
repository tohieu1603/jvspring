package com.example.order_service.exception;

import com.microservices.common.exception.BusinessException;

public class EmptyCartException extends BusinessException {
    public EmptyCartException() {
        super("EMPTY_CART", "Cannot create order from empty cart");
    }
}
