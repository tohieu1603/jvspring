package com.example.order_service.exception;

import com.microservices.common.exception.ErrorCode;

import com.example.order_service.domain.OrderStatus;
import com.microservices.common.exception.BusinessException;

public class OrderNotCancellableException extends BusinessException {
    public OrderNotCancellableException(Long orderId, OrderStatus currentStatus) {
        super(ErrorCode.INVALID_REQUEST,
              "Order " + orderId + " cannot be cancelled. Current status: " + currentStatus);
    }
}
