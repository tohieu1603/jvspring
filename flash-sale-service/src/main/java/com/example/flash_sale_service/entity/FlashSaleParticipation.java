package com.example.flash_sale_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Tracks each user's participation in a flash sale.
 * Used to enforce per-user quantity limits (maxPerUser).
 */
@Entity
@Table(
    name = "flash_sale_participations",
    indexes = {
        @Index(name = "idx_participation_sale_user", columnList = "saleId, userId")
    }
)
public class FlashSaleParticipation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long saleId;

    @Column(nullable = false)
    private Long userId;

    /** Number of slots this user has claimed in this sale. */
    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, updatable = false)
    private Instant participatedAt;

    public FlashSaleParticipation() {}

    @PrePersist
    void prePersist() {
        this.participatedAt = Instant.now();
    }

    // Getters
    public Long getId() { return id; }
    public Long getSaleId() { return saleId; }
    public Long getUserId() { return userId; }
    public int getQuantity() { return quantity; }
    public Instant getParticipatedAt() { return participatedAt; }

    // Setters
    public void setSaleId(Long saleId) { this.saleId = saleId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
