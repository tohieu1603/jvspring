package com.example.cart_service.exception;

import com.microservices.common.exception.BusinessException;

public class CartItemNotFoundException extends BusinessException {
    public CartItemNotFoundException(Long userId, Long productId) {
        super("CART_ITEM_NOT_FOUND",
              "Cart item not found for user " + userId + " and product " + productId);
    }
}
