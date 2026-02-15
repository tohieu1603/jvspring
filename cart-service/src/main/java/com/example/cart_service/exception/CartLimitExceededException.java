package com.example.cart_service.exception;

import com.microservices.common.exception.BusinessException;

public class CartLimitExceededException extends BusinessException {
    public CartLimitExceededException(int maxItems) {
        super("CART_LIMIT_EXCEEDED", "Cart cannot have more than " + maxItems + " items");
    }
}
