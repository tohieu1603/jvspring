package com.example.voucher_service.repository;

import com.example.voucher_service.entity.VoucherUsageRecord;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for per-user voucher usage tracking.
 */
@Repository
public interface VoucherUsageRecordRepository extends JpaRepository<VoucherUsageRecord, Long> {

    /**
     * Count how many times a user has used a specific voucher.
     * Used to enforce usageLimitPerUser.
     */
    long countByVoucherIdAndUserId(Long voucherId, Long userId);

    /**
     * Find a usage record by orderId — used for idempotent release.
     * Returns empty if no record exists (order was never applied or already released).
     */
    Optional<VoucherUsageRecord> findByOrderId(String orderId);

    /**
     * Delete by orderId when releasing a voucher.
     */
    void deleteByOrderId(String orderId);
}
