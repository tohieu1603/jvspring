package com.example.flash_sale_service.exception;

public class FlashSaleNotFoundException extends RuntimeException {

    public FlashSaleNotFoundException(Long id) {
        super("Flash sale not found with id: " + id);
    }
}
