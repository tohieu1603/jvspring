package com.example.payment_service.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class InitiatePaymentRequest {

    @NotBlank
    private String orderId;

    @NotNull
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    /**
     * ISO 4217 currency code (e.g. "VND", "USD").
     * Validated as not-blank so clients cannot submit an empty string.
     * Defaults to "VND" in the service layer when null.
     */
    @NotBlank(message = "Currency must not be blank")
    private String currency;

    @NotNull
    private String method;

    /**
     * Optional client-supplied idempotency key.
     * When provided, a second request with the same key returns the existing payment
     * instead of creating a duplicate, making initiatePayment() safe to retry.
     */
    private String idempotencyKey;

    public InitiatePaymentRequest() {}

    public InitiatePaymentRequest(String orderId, BigDecimal amount, String currency, String method) {
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.method = method;
    }

    public String getOrderId() { return orderId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getMethod() { return method; }
    public String getIdempotencyKey() { return idempotencyKey; }

    public void setOrderId(String orderId) { this.orderId = orderId; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public void setCurrency(String currency) { this.currency = currency; }
    public void setMethod(String method) { this.method = method; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
