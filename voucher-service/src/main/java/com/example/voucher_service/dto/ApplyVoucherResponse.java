package com.example.voucher_service.dto;

import java.math.BigDecimal;

public class ApplyVoucherResponse {

    private final String code;
    private final BigDecimal discountAmount;
    private final BigDecimal finalAmount;
    private final String message;

    private ApplyVoucherResponse(Builder b) {
        this.code = b.code;
        this.discountAmount = b.discountAmount;
        this.finalAmount = b.finalAmount;
        this.message = b.message;
    }

    public String getCode() { return code; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getFinalAmount() { return finalAmount; }
    public String getMessage() { return message; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String code;
        private BigDecimal discountAmount;
        private BigDecimal finalAmount;
        private String message;

        public Builder code(String code) { this.code = code; return this; }
        public Builder discountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; return this; }
        public Builder finalAmount(BigDecimal finalAmount) { this.finalAmount = finalAmount; return this; }
        public Builder message(String message) { this.message = message; return this; }
        public ApplyVoucherResponse build() { return new ApplyVoucherResponse(this); }
    }
}
