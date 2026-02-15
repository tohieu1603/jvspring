package com.example.order_service.exception;

import com.example.order_service.domain.OrderStatus;
import com.microservices.common.exception.BusinessException;

public class OrderNotCancellableException extends BusinessException {
    public OrderNotCancellableException(Long orderId, OrderStatus currentStatus) {
        super("ORDER_NOT_CANCELLABLE",
              "Order " + orderId + " cannot be cancelled. Current status: " + currentStatus);
    }
}
