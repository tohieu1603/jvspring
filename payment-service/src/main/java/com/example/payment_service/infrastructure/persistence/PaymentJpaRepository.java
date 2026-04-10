package com.example.payment_service.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentJpaRepository extends JpaRepository<PaymentJpaEntity, Long> {

    Optional<PaymentJpaEntity> findByOrderId(String orderId);

    /**
     * Acquires a pessimistic write lock on the payment row for the given orderId.
     * Used in initiatePayment() to prevent race conditions where two concurrent
     * requests for the same order slip past the findByOrderId() check simultaneously.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PaymentJpaEntity p WHERE p.orderId = :orderId")
    Optional<PaymentJpaEntity> findByOrderIdWithLock(@Param("orderId") String orderId);

    /**
     * Looks up an existing payment by client-supplied idempotency key.
     * Returns the previously created payment so the caller gets an identical response.
     */
    Optional<PaymentJpaEntity> findByIdempotencyKey(String idempotencyKey);

    Page<PaymentJpaEntity> findByUserId(Long userId, Pageable pageable);

    Page<PaymentJpaEntity> findByUserIdAndStatus(Long userId, String status, Pageable pageable);
}
