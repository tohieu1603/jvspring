package com.example.flash_sale_service.repository;

import com.example.flash_sale_service.entity.FlashSaleJpaEntity;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface FlashSaleJpaRepository extends JpaRepository<FlashSaleJpaEntity, Long> {

    @Query("SELECT f FROM FlashSaleJpaEntity f WHERE f.status = 'ACTIVE' AND f.startTime <= :now AND f.endTime >= :now")
    Page<FlashSaleJpaEntity> findActiveSales(@Param("now") Instant now, Pageable pageable);

    Page<FlashSaleJpaEntity> findAll(Pageable pageable);

    /**
     * Fetches a flash sale by id with a PESSIMISTIC_WRITE lock.
     * Use this when updating reservedSlots to prevent concurrent count mismatch.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM FlashSaleJpaEntity f WHERE f.id = :id")
    Optional<FlashSaleJpaEntity> findByIdWithLock(@Param("id") Long id);
}
