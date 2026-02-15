package com.example.order_service.exception;

import com.microservices.common.exception.BusinessException;

public class OrderNotFoundException extends BusinessException {
    public OrderNotFoundException(Long orderId) {
        super("ORDER_NOT_FOUND", "Order not found with id: " + orderId);
    }
}
