package com.example.payment_service.application.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class PaymentDTO {

    private final Long id;
    private final String orderId;
    private final Long userId;
    private final BigDecimal amount;
    private final String currency;
    private final String method;
    private final String status;
    private final String transactionId;
    private final String gatewayResponse;
    private final Instant paidAt;
    private final String notes;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Long version;

    // SePay QR payment info
    private final String qrCodeUrl;
    private final String bankCode;
    private final String bankAccount;
    private final String accountName;
    private final String transferContent;

    // MoMo / e-wallet redirect URL
    private final String payUrl;

    /** Client-supplied idempotency key (echoed back so callers can verify dedup). */
    private final String idempotencyKey;

    /** Amount actually refunded; null until a refund is processed. */
    private final BigDecimal refundAmount;

    private PaymentDTO(Builder b) {
        this.id = b.id;
        this.orderId = b.orderId;
        this.userId = b.userId;
        this.amount = b.amount;
        this.currency = b.currency;
        this.method = b.method;
        this.status = b.status;
        this.transactionId = b.transactionId;
        this.gatewayResponse = b.gatewayResponse;
        this.paidAt = b.paidAt;
        this.notes = b.notes;
        this.createdAt = b.createdAt;
        this.updatedAt = b.updatedAt;
        this.version = b.version;
        this.qrCodeUrl = b.qrCodeUrl;
        this.bankCode = b.bankCode;
        this.bankAccount = b.bankAccount;
        this.accountName = b.accountName;
        this.transferContent = b.transferContent;
        this.payUrl = b.payUrl;
        this.idempotencyKey = b.idempotencyKey;
        this.refundAmount = b.refundAmount;
    }

    public Long getId() { return id; }
    public String getOrderId() { return orderId; }
    public Long getUserId() { return userId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getMethod() { return method; }
    public String getStatus() { return status; }
    public String getTransactionId() { return transactionId; }
    public String getGatewayResponse() { return gatewayResponse; }
    public Instant getPaidAt() { return paidAt; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }
    public String getQrCodeUrl() { return qrCodeUrl; }
    public String getBankCode() { return bankCode; }
    public String getBankAccount() { return bankAccount; }
    public String getAccountName() { return accountName; }
    public String getTransferContent() { return transferContent; }
    public String getPayUrl() { return payUrl; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public BigDecimal getRefundAmount() { return refundAmount; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private Long id;
        private String orderId;
        private Long userId;
        private BigDecimal amount;
        private String currency;
        private String method;
        private String status;
        private String transactionId;
        private String gatewayResponse;
        private Instant paidAt;
        private String notes;
        private Instant createdAt;
        private Instant updatedAt;
        private Long version;
        private String qrCodeUrl;
        private String bankCode;
        private String bankAccount;
        private String accountName;
        private String transferContent;
        private String payUrl;
        private String idempotencyKey;
        private BigDecimal refundAmount;

        public Builder id(Long id) { this.id = id; return this; }
        public Builder orderId(String orderId) { this.orderId = orderId; return this; }
        public Builder userId(Long userId) { this.userId = userId; return this; }
        public Builder amount(BigDecimal amount) { this.amount = amount; return this; }
        public Builder currency(String currency) { this.currency = currency; return this; }
        public Builder method(String method) { this.method = method; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder transactionId(String transactionId) { this.transactionId = transactionId; return this; }
        public Builder gatewayResponse(String gatewayResponse) { this.gatewayResponse = gatewayResponse; return this; }
        public Builder paidAt(Instant paidAt) { this.paidAt = paidAt; return this; }
        public Builder notes(String notes) { this.notes = notes; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }
        public Builder version(Long version) { this.version = version; return this; }
        public Builder qrCodeUrl(String qrCodeUrl) { this.qrCodeUrl = qrCodeUrl; return this; }
        public Builder bankCode(String bankCode) { this.bankCode = bankCode; return this; }
        public Builder bankAccount(String bankAccount) { this.bankAccount = bankAccount; return this; }
        public Builder accountName(String accountName) { this.accountName = accountName; return this; }
        public Builder transferContent(String transferContent) { this.transferContent = transferContent; return this; }
        public Builder payUrl(String payUrl) { this.payUrl = payUrl; return this; }
        public Builder idempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; return this; }
        public Builder refundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; return this; }
        public PaymentDTO build() { return new PaymentDTO(this); }
    }
}
