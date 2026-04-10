package com.example.payment_service.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "payments",
    uniqueConstraints = {
        // Prevents duplicate payments for the same order (race condition guard at DB level)
        @UniqueConstraint(name = "uk_payments_order_id", columnNames = "orderId"),
        // Prevents duplicate submissions with the same idempotency key
        @UniqueConstraint(name = "uk_payments_idempotency_key", columnNames = "idempotencyKey")
    }
)
public class PaymentJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String orderId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private BigDecimal amount;

    private String currency = "VND";

    private String method;

    private String status;

    private String transactionId;

    @Column(columnDefinition = "TEXT")
    private String gatewayResponse;

    private Instant paidAt;

    @Column(columnDefinition = "TEXT")
    private String notes;

    private Instant createdAt;

    private Instant updatedAt;

    @Version
    private Long version;

    /**
     * Client-supplied idempotency key to prevent duplicate submissions.
     * Nullable — clients that do not supply a key get no idempotency guarantee
     * beyond the orderId unique constraint.
     */
    @Column(unique = true)
    private String idempotencyKey;

    /**
     * Amount actually refunded (supports partial refunds).
     * Null until a refund is processed.
     */
    @Column(precision = 19, scale = 4)
    private BigDecimal refundAmount;

    // Required by JPA
    public PaymentJpaEntity() {}

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    /**
     * Factory method — creates a new PENDING payment entity.
     * idempotencyKey and refundAmount are left null and must be set separately.
     */
    public static PaymentJpaEntity create(String orderId, Long userId, BigDecimal amount,
                                          String currency, String method, String status) {
        PaymentJpaEntity e = new PaymentJpaEntity();
        e.orderId = orderId;
        e.userId = userId;
        e.amount = amount;
        e.currency = (currency != null) ? currency : "VND";
        e.method = method;
        e.status = status;
        return e;
    }

    // Getters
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
    public String getIdempotencyKey() { return idempotencyKey; }
    public BigDecimal getRefundAmount() { return refundAmount; }

    // Setters for mutable state fields
    public void setStatus(String status) { this.status = status; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public void setGatewayResponse(String gatewayResponse) { this.gatewayResponse = gatewayResponse; }
    public void setPaidAt(Instant paidAt) { this.paidAt = paidAt; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }
}
