package com.example.inventory_service.infrastructure.persistence.jpa.entity;

import java.time.Instant;
import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;
import lombok.*;

/**
 * Persists reservation items per orderId to support:
 * 1. Idempotency - detect duplicate reserve calls for same orderId.
 * 2. gRPC release/confirm - recover items map when caller only provides orderId.
 */
@Entity
@Table(name = "stock_reservation_records", indexes = {
    @Index(name = "idx_reservation_order_id", columnList = "orderId", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockReservationRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Matches ReservationRequest.orderId - unique per reservation. */
    @Column(nullable = false, unique = true)
    private String orderId;

    /**
     * JSON-serialized map of productId -> quantity.
     * Stored as JSON column for simplicity; avoids a separate join table.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "TEXT")
    private Map<Long, Integer> items;

    /** ACTIVE = reserved but not yet released/confirmed. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public enum ReservationStatus {
        ACTIVE, RELEASED, CONFIRMED
    }
}
