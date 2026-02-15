package com.example.inventory_service.infrastructure.persistence.jpa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.inventory_service.infrastructure.persistence.jpa.entity.InventoryJpaEntity;

import jakarta.persistence.LockModeType;

@Repository
public interface InventoryJpaRepository extends JpaRepository<InventoryJpaEntity, Long> {

    Optional<InventoryJpaEntity> findByProductId(Long productId);

    Optional<InventoryJpaEntity> findBySku(String sku);

    List<InventoryJpaEntity> findByProductIdIn(List<Long> productIds);

    /**
     * Pessimistic write lock for critical stock operations.
     * Use when you need to ensure exclusive access during a transaction.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryJpaEntity i WHERE i.productId IN :productIds")
    List<InventoryJpaEntity> findByProductIdInWithLock(@Param("productIds") List<Long> productIds);

    @Query("SELECT i FROM InventoryJpaEntity i WHERE (i.quantity - i.reservedQuantity) <= i.minStockLevel")
    List<InventoryJpaEntity> findLowStockItems();

    boolean existsByProductId(Long productId);

    boolean existsBySku(String sku);
}
