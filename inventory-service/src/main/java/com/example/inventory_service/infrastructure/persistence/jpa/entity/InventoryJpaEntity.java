package com.example.inventory_service.infrastructure.persistence.jpa.entity;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.*;

/**
 * Inventory entity with optimistic locking to prevent race conditions.
 * @Version ensures concurrent updates fail-fast rather than corrupt data.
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

    @Column(nullable = false)
    private Integer reservedQuantity = 0;

    @Column(nullable = false)
    private Integer minStockLevel = 0;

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
     * Available quantity = total - reserved
     */
    public Integer getAvailableQuantity() {
        return quantity - reservedQuantity;
    }

    /**
     * Check if can reserve quantity
     */
    public boolean canReserve(int amount) {
        return getAvailableQuantity() >= amount;
    }

    /**
     * Reserve stock for an order
     */
    public void reserve(int amount) {
        if (!canReserve(amount)) {
            throw new IllegalStateException("Insufficient stock for reservation");
        }
        this.reservedQuantity += amount;
    }

    /**
     * Release reserved stock (order cancelled)
     */
    public void releaseReservation(int amount) {
        this.reservedQuantity = Math.max(0, this.reservedQuantity - amount);
    }

    /**
     * Confirm reservation (order completed) - deduct from actual quantity
     */
    public void confirmReservation(int amount) {
        this.quantity -= amount;
        this.reservedQuantity -= amount;
    }

    /**
     * Add stock (restock)
     */
    public void addStock(int amount) {
        this.quantity += amount;
    }

    /**
     * Check if stock is low
     */
    public boolean isLowStock() {
        return getAvailableQuantity() <= minStockLevel;
    }
}
