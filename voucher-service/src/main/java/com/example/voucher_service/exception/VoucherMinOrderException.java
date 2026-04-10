package com.example.voucher_service.exception;

import java.math.BigDecimal;

public class VoucherMinOrderException extends RuntimeException {

    public VoucherMinOrderException(String code, BigDecimal minOrderAmount) {
        super("Voucher '" + code + "' requires a minimum order amount of " + minOrderAmount);
    }
}
