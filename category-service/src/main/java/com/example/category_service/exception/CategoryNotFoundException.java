package com.example.category_service.exception;

import com.microservices.common.exception.ResourceNotFoundException;

/**
 * Category-specific not found exception.
 * Extends common ResourceNotFoundException for consistency.
 */
public class CategoryNotFoundException extends ResourceNotFoundException {

    public CategoryNotFoundException(Long id) {
        super("Category", id);
    }

    public CategoryNotFoundException(String message) {
        super(message);
    }
}
