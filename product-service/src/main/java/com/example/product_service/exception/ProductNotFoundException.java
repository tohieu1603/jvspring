package com.example.product_service.exception;

import com.microservices.common.exception.ResourceNotFoundException;

public class ProductNotFoundException extends ResourceNotFoundException {
    public ProductNotFoundException(Long id) {
        super("Product", id);
    }
    public ProductNotFoundException(String message) {
        super(message);
    }
}
