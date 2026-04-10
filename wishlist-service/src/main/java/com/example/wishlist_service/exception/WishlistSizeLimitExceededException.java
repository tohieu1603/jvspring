package com.example.wishlist_service.exception;

public class WishlistSizeLimitExceededException extends RuntimeException {

    public WishlistSizeLimitExceededException(String message) {
        super(message);
    }
}
