package com.example.cart_service.exception;

import com.microservices.common.exception.BusinessException;

public class ServiceUnavailableException extends BusinessException {
    public ServiceUnavailableException(String message) {
        super("SERVICE_UNAVAILABLE", message);
    }
}
