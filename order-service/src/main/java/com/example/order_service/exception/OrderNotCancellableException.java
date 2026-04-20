package com.example.order_service.exception;

import com.example.order_service.domain.model.order.OrderStatus;
import com.microservices.common.exception.BusinessException;
import com.microservices.common.exception.ErrorCode;

public class OrderNotCancellableException extends BusinessException {
    public OrderNotCancellableException(Long orderId, OrderStatus currentStatus) {
        super(ErrorCode.INVALID_REQUEST,
              "Order " + orderId + " cannot be cancelled. Current status: " + currentStatus);
    }
}
