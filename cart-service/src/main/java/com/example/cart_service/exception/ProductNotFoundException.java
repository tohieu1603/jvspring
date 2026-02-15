package com.example.cart_service.exception;

import com.microservices.common.exception.BusinessException;

public class ProductNotFoundException extends BusinessException {
    public ProductNotFoundException(Long productId) {
        super("PRODUCT_NOT_FOUND", "Product not found with id: " + productId);
    }
}
