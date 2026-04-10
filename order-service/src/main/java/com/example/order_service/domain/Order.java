package com.example.order_service.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders", indexes = {
    @Index(name = "idx_order_user_id", columnList = "user_id"),
    @Index(name = "idx_order_idempotency_key", columnList = "idempotency_key", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 64)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "shipping_address", length = 500)
    private String shippingAddress;

    @Column(name = "notes", length = 1000)
    private String notes;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    /** Timestamp set when order reaches DELIVERED status; used for return-window validation. */
    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    /**
     * The reservation ID returned by inventory service during the saga.
     * Stored here so both release and confirm use the same ID instead of
     * constructing an ad-hoc "order-<id>" string.
     */
    @Column(name = "reservation_id", length = 128)
    private String reservationId;

    /**
     * The voucher code applied to this order (if any).
     * Stored to allow the cancellation saga to release the voucher usage.
     */
    @Column(name = "voucher_code", length = 64)
    private String voucherCode;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = OrderStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
        recalculateTotal();
    }

    public void removeItem(OrderItem item) {
        items.remove(item);
        item.setOrder(null);
        recalculateTotal();
    }

    private void recalculateTotal() {
        this.totalAmount = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ---------------------------------------------------------------------------
    // Saga state transitions — each validates the required predecessor state
    // to enforce the state machine and prevent illegal jumps.
    // ---------------------------------------------------------------------------

    public void markInventoryReserved() {
        if (this.status != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to INVENTORY_RESERVED");
        }
        this.status = OrderStatus.INVENTORY_RESERVED;
    }

    /** Only allowed from INVENTORY_RESERVED. */
    public void markPaymentPending() {
        if (this.status != OrderStatus.INVENTORY_RESERVED) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to PAYMENT_PENDING");
        }
        this.status = OrderStatus.PAYMENT_PENDING;
    }

    /** Only allowed from PAYMENT_PENDING. */
    public void markPaymentCompleted() {
        if (this.status != OrderStatus.PAYMENT_PENDING) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to PAYMENT_COMPLETED");
        }
        this.status = OrderStatus.PAYMENT_COMPLETED;
    }

    /** Only allowed from PAYMENT_COMPLETED. */
    public void markConfirmed() {
        if (this.status != OrderStatus.PAYMENT_COMPLETED) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to CONFIRMED");
        }
        this.status = OrderStatus.CONFIRMED;
        this.completedAt = LocalDateTime.now();
    }

    /** Only allowed from CONFIRMED. */
    public void markShipped() {
        if (this.status != OrderStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to SHIPPED");
        }
        this.status = OrderStatus.SHIPPED;
    }

    /** Only allowed from SHIPPED. Records deliveredAt timestamp for return-window calculations. */
    public void markDelivered() {
        if (this.status != OrderStatus.SHIPPED) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to DELIVERED");
        }
        this.status = OrderStatus.DELIVERED;
        this.deliveredAt = LocalDateTime.now();
    }

    /**
     * Cancel the order. Only allowed from states listed in {@link #canBeCancelled()}.
     *
     * @param reason human-readable reason stored in failureReason
     */
    public void markCancelled(String reason) {
        if (!canBeCancelled()) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to CANCELLED");
        }
        this.status = OrderStatus.CANCELLED;
        this.failureReason = reason;
    }

    /** FAILED is the saga compensation terminal state — no predecessor restriction needed. */
    public void markFailed(String reason) {
        this.status = OrderStatus.FAILED;
        this.failureReason = reason;
    }

    /** Returns true when the order is still in a cancellable state. */
    public boolean canBeCancelled() {
        return status == OrderStatus.PENDING ||
               status == OrderStatus.INVENTORY_RESERVED ||
               status == OrderStatus.PAYMENT_PENDING;
    }
}
