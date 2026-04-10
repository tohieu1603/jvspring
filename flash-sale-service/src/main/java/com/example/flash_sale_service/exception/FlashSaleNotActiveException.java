package com.example.flash_sale_service.exception;

public class FlashSaleNotActiveException extends RuntimeException {

    public FlashSaleNotActiveException(Long saleId) {
        super("Flash sale is not active or outside time window for sale id: " + saleId);
    }
}
