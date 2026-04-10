package com.example.order_service.exception;

import com.microservices.common.exception.ErrorCode;

import com.microservices.common.exception.BusinessException;

public class ServiceUnavailableException extends BusinessException {
    public ServiceUnavailableException(String serviceName) {
        super(ErrorCode.SERVICE_UNAVAILABLE, serviceName + " is unavailable");
    }
}
