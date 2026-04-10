package com.example.flash_sale_service.exception;

public class FlashSaleFullException extends RuntimeException {

    public FlashSaleFullException(Long saleId) {
        super("Flash sale is full, no slots available for sale id: " + saleId);
    }

    /** Used when a per-user quota is exceeded; carries a custom detail message. */
    public FlashSaleFullException(Long saleId, String detail) {
        super(detail);
    }
}
