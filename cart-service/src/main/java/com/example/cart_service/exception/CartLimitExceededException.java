package com.example.cart_service.exception;

import com.microservices.common.exception.BusinessException;
import com.microservices.common.exception.ErrorCode;

public class CartLimitExceededException extends BusinessException {

    public CartLimitExceededException(int maxItems) {
        super(ErrorCode.INVALID_REQUEST, "Cart cannot have more than " + maxItems + " items");
    }

    /** Used when the limit message is already composed (e.g. per-item quantity cap). */
    public CartLimitExceededException(String message) {
        super(ErrorCode.INVALID_REQUEST, message);
    }
}
