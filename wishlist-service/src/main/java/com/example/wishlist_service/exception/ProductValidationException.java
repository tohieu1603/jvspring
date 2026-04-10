package com.example.wishlist_service.exception;

/**
 * Thrown when a product fails validation against catalog-service
 * (e.g. does not exist or is inactive).
 */
public class ProductValidationException extends RuntimeException {

    public ProductValidationException(String message) {
        super(message);
    }
}
