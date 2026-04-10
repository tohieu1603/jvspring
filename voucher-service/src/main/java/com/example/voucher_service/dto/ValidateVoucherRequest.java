package com.example.voucher_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public class ValidateVoucherRequest {

    @NotBlank(message = "Code is required")
    private String code;

    @NotNull(message = "Order amount is required")
    @Positive(message = "Order amount must be positive")
    private BigDecimal orderAmount;

    /** The user applying the voucher. Required for per-user limit enforcement and targetUserIds check. */
    @NotNull(message = "userId is required")
    private Long userId;

    /**
     * The order ID for which the voucher is being applied.
     * Used to create an idempotent usage record that can be deleted on release.
     */
    @NotBlank(message = "orderId is required")
    private String orderId;

    /**
     * Optional list of product IDs in the order.
     * Required when the voucher has applicableProductIds restrictions.
     * May be null/empty if the caller does not supply product context.
     */
    private List<Long> productIds;

    public String getCode() { return code; }
    public BigDecimal getOrderAmount() { return orderAmount; }
    public Long getUserId() { return userId; }
    public String getOrderId() { return orderId; }
    public List<Long> getProductIds() { return productIds; }

    public void setCode(String code) { this.code = code; }
    public void setOrderAmount(BigDecimal orderAmount) { this.orderAmount = orderAmount; }
    public void setUserId(Long userId) { this.userId = userId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public void setProductIds(List<Long> productIds) { this.productIds = productIds; }
}
