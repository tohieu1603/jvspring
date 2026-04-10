package com.example.voucher_service.exception;

public class VoucherExpiredException extends RuntimeException {

    public VoucherExpiredException(String code) {
        super("Voucher '" + code + "' is expired or not yet started");
    }
}
