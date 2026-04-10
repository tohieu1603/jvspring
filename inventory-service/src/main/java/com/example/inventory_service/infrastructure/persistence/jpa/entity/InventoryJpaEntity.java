package com.example.inventory_service.infrastructure.persistence.jpa.entity;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.*;

/**
 * Inventory entity with optimistic locking to prevent race conditions.
 * @Version ensures concurrent updates fail-fast rather than corrupt data.
 *
 * Quantity invariants enforced by every mutation method:
 *   quantity          >= 0
 *   reservedQuantity  >= 0
 *   availableQuantity (quantity - reservedQuantity) >= 0
 */
@Entity
@Table(name = "inventory", indexes = {
    @Index(name = "idx_inventory_product", columnList = "productId", unique = true),
    @Index(name = "idx_inventory_sku", columnList = "sku", unique = true)
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class InventoryJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long productId;

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Column(nullable = false)
    private Integer quantity;

    // No inline initializer: @Builder ignores initializers without @Builder.Default.
    // All callers set this explicitly via builder or setter.
    @Column(nullable = false)
    private Integer reservedQuantity;

    // No inline initializer: @Builder ignores initializers without @Builder.Default.
    // All callers set this explicitly via builder or setter.
    @Column(nullable = false)
    private Integer minStockLevel;

    @Column(nullable = false)
    private Instant lastUpdated;

    /**
     * Optimistic locking - prevents concurrent update conflicts.
     * When 2 requests try to update same record, one will fail with OptimisticLockException.
     */
    @Version
    private Long version;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        lastUpdated = Instant.now();
    }

    /**
     * Available quantity = total - reserved.
     */
    public Integer getAvailableQuantity() {
        return quantity - reservedQuantity;
    }

    /**
     * Check if can reserve amount without going below zero available.
     */
    public boolean canReserve(int amount) {
        return getAvailableQuantity() >= amount;
    }

    /**
     * Reserve stock for an order.
     * Guards: amount must be positive; available quantity must remain >= 0.
     */
    public void reserve(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Reserve amount must be positive, got: " + amount);
        }
        if (!canReserve(amount)) {
            throw new IllegalStateException(
                String.format("Insufficient stock for reservation: available=%d, requested=%d",
                    getAvailableQuantity(), amount));
        }
        this.reservedQuantity += amount;
    }

    /**
     * Release reserved stock (order cancelled / saga compensation).
     * Uses Math.max so double-releases are safe (idempotent, floors at 0).
     * Guards: amount must be positive.
     */
    public void releaseReservation(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Release amount must be positive, got: " + amount);
        }
        this.reservedQuantity = Math.max(0, this.reservedQuantity - amount);
    }

    /**
     * Confirm reservation (order completed) - deduct from actual quantity.
     * Both quantity and reservedQuantity are decremented together in a single
     * method to prevent partial updates leaving the entity in an inconsistent state.
     * Guards: neither field may go below zero.
     */
    public void confirmReservation(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Confirm amount must be positive, got: " + amount);
        }
        if (this.quantity < amount) {
            throw new IllegalStateException(
                String.format("Cannot confirm: quantity=%d < amount=%d", this.quantity, amount));
        }
        if (this.reservedQuantity < amount) {
            throw new IllegalStateException(
                String.format("Cannot confirm: reservedQuantity=%d < amount=%d", this.reservedQuantity, amount));
        }
        // Atomic within this method: both fields change together
        this.quantity -= amount;
        this.reservedQuantity -= amount;
    }

    /**
     * Add stock (restock).
     * Guards: amount must be positive.
     */
    public void addStock(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Add stock amount must be positive, got: " + amount);
        }
        this.quantity += amount;
    }

    /**
     * Check if available stock is at or below the minimum threshold.
     */
    public boolean isLowStock() {
        return getAvailableQuantity() <= minStockLevel;
    }
}
