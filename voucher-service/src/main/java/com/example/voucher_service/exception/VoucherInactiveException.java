package com.example.voucher_service.exception;

public class VoucherInactiveException extends RuntimeException {

    public VoucherInactiveException(String code) {
        super("Voucher '" + code + "' is deactivated");
    }
}
