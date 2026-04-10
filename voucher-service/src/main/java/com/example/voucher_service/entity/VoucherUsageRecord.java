package com.example.voucher_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Tracks per-user voucher usage to enforce usageLimitPerUser.
 * One record is written for each successful voucher application and deleted on release.
 */
@Entity
@Table(
    name = "voucher_usage_records",
    indexes = {
        // Fast lookup: how many times did userId use voucherId?
        @Index(name = "idx_usage_voucher_user", columnList = "voucherId, userId"),
        // Idempotency lookup: was this orderId already applied?
        @Index(name = "idx_usage_order", columnList = "orderId")
    }
)
public class VoucherUsageRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** FK-like reference to the voucher (not a JPA @ManyToOne to avoid join cost). */
    @Column(nullable = false)
    private Long voucherId;

    /** The user who applied the voucher. */
    @Column(nullable = false)
    private Long userId;

    /** The order for which the voucher was applied — used for idempotent release. */
    @Column(nullable = false, unique = true)
    private String orderId;

    /** Timestamp when the voucher was applied. */
    @Column(nullable = false)
    private Instant usedAt;

    // Required by JPA
    public VoucherUsageRecord() {}

    public VoucherUsageRecord(Long voucherId, Long userId, String orderId) {
        this.voucherId = voucherId;
        this.userId = userId;
        this.orderId = orderId;
        this.usedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getVoucherId() { return voucherId; }
    public Long getUserId() { return userId; }
    public String getOrderId() { return orderId; }
    public Instant getUsedAt() { return usedAt; }
}
