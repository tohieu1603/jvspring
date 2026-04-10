package com.example.flash_sale_service.repository;

import com.example.flash_sale_service.entity.FlashSaleParticipation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Repository for per-user participation records.
 */
public interface FlashSaleParticipationRepository extends JpaRepository<FlashSaleParticipation, Long> {

    /**
     * Returns the participation record for a given (saleId, userId) pair, if it exists.
     */
    Optional<FlashSaleParticipation> findBySaleIdAndUserId(Long saleId, Long userId);

    /**
     * Returns total quantity claimed by a user in a sale.
     * Returns 0 if no record exists.
     */
    @Query("SELECT COALESCE(SUM(p.quantity), 0) FROM FlashSaleParticipation p " +
           "WHERE p.saleId = :saleId AND p.userId = :userId")
    int sumQuantityBySaleIdAndUserId(@Param("saleId") Long saleId, @Param("userId") Long userId);
}
