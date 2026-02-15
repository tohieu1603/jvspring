package com.example.product_service.exception;

import com.microservices.common.exception.ResourceNotFoundException;

public class VariantNotFoundException extends ResourceNotFoundException {
    public VariantNotFoundException(Long id) {
        super("Variant", id);
    }

    public VariantNotFoundException(String identifier) {
        super("Variant not found: " + identifier);
    }
}
