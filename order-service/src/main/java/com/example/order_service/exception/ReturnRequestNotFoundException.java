package com.example.order_service.exception;

import com.microservices.common.exception.BusinessException;
import com.microservices.common.exception.ErrorCode;

public class ReturnRequestNotFoundException extends BusinessException {
    public ReturnRequestNotFoundException(Long returnRequestId) {
        super(ErrorCode.RESOURCE_NOT_FOUND, "Return request not found with id: " + returnRequestId);
    }
}
