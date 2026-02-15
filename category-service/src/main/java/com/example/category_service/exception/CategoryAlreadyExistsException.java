package com.example.category_service.exception;

import com.microservices.common.exception.ResourceAlreadyExistsException;

/**
 * Category-specific already exists exception.
 * Extends common ResourceAlreadyExistsException for consistency.
 */
public class CategoryAlreadyExistsException extends ResourceAlreadyExistsException {

    public CategoryAlreadyExistsException(String name) {
        super("Category", name);
    }
}
