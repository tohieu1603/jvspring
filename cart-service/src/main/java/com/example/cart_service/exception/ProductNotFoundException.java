package com.example.cart_service.exception;

import com.microservices.common.exception.ErrorCode;

import com.microservices.common.exception.BusinessException;

public class ProductNotFoundException extends BusinessException {
    public ProductNotFoundException(Long productId) {
        super(ErrorCode.RESOURCE_NOT_FOUND, "Product not found with id: " + productId);
    }
}
