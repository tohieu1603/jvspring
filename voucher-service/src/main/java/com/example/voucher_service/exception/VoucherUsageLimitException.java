package com.example.voucher_service.exception;

public class VoucherUsageLimitException extends RuntimeException {

    public VoucherUsageLimitException(String code) {
        super("Voucher '" + code + "' has reached its usage limit");
    }
}
