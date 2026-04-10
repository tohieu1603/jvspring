package com.example.inventory_service.infrastructure.persistence.jpa.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.inventory_service.infrastructure.persistence.jpa.entity.StockReservationRecord;

/**
 * Repository for reservation records used for idempotency and gRPC item lookup.
 */
@Repository
public interface StockReservationRecordRepository extends JpaRepository<StockReservationRecord, Long> {

    Optional<StockReservationRecord> findByOrderId(String orderId);

    boolean existsByOrderId(String orderId);
}
