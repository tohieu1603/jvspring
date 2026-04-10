package com.example.payment_service.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

/**
 * Request body for refund operations.
 * refundAmount supports partial refunds; when null the full payment amount is refunded.
 */
public class RefundRequest {

    @NotBlank
    private String reason;

    /**
     * Amount to refund.  Must be > 0 when provided.
     * If null, the full original payment amount is refunded.
     * The service validates refundAmount <= original amount.
     */
    @DecimalMin(value = "0.01", message = "Refund amount must be greater than zero")
    private BigDecimal refundAmount;

    public RefundRequest() {}

    public RefundRequest(String reason) {
        this.reason = reason;
    }

    public RefundRequest(String reason, BigDecimal refundAmount) {
        this.reason = reason;
        this.refundAmount = refundAmount;
    }

    public String getReason() { return reason; }
    public BigDecimal getRefundAmount() { return refundAmount; }

    public void setReason(String reason) { this.reason = reason; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }
}
