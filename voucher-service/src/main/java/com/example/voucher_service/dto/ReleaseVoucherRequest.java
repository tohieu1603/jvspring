package com.example.voucher_service.dto;

import jakarta.validation.constraints.NotBlank;

public class ReleaseVoucherRequest {

    @NotBlank(message = "Code is required")
    private String code;

    /**
     * The order ID for idempotent release.
     * If no usage record exists for this orderId, release is skipped (prevents double-decrement).
     */
    @NotBlank(message = "orderId is required")
    private String orderId;

    public String getCode() { return code; }
    public String getOrderId() { return orderId; }

    public void setCode(String code) { this.code = code; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
}
