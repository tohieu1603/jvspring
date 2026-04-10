package com.example.catalog_service.infrastructure.persistence.jpa.repository;

import com.example.catalog_service.infrastructure.persistence.jpa.entity.VariantJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface VariantJpaRepository extends JpaRepository<VariantJpaEntity, Long> {

    Optional<VariantJpaEntity> findBySku(String sku);

    boolean existsBySku(String sku);

    @Query("SELECT v FROM VariantJpaEntity v WHERE v.product.id = :prodId")
    List<VariantJpaEntity> findByProdId(@Param("prodId") Long prodId);

    @Query("SELECT v FROM VariantJpaEntity v WHERE v.product.id = :prodId AND v.status = 'ACTIVE'")
    List<VariantJpaEntity> findActiveByProdId(@Param("prodId") Long prodId);

    @Query("SELECT v FROM VariantJpaEntity v LEFT JOIN FETCH v.attrs WHERE v.id = :id")
    Optional<VariantJpaEntity> findByIdWithAttrs(@Param("id") Long id);

    @Query("SELECT v FROM VariantJpaEntity v LEFT JOIN FETCH v.attrs WHERE v.sku = :sku")
    Optional<VariantJpaEntity> findBySkuWithAttrs(@Param("sku") String sku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM VariantJpaEntity v WHERE v.id = :id")
    Optional<VariantJpaEntity> findByIdWithLock(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM VariantJpaEntity v WHERE v.sku IN :skus")
    List<VariantJpaEntity> findBySkuInWithLock(@Param("skus") List<String> skus);

    List<VariantJpaEntity> findByIdIn(List<Long> ids);

    @Query("SELECT v FROM VariantJpaEntity v WHERE v.qty <= :threshold AND v.status = 'ACTIVE'")
    List<VariantJpaEntity> findLowStock(@Param("threshold") int threshold);

    /**
     * Soft-delete a variant by setting status to INACTIVE and recording deletedAt timestamp.
     * Used instead of physical DELETE to preserve audit history.
     */
    @Modifying
    @Query("UPDATE VariantJpaEntity v SET v.status = 'INACTIVE', v.deletedAt = :deletedAt WHERE v.id = :id")
    void softDeleteById(@Param("id") Long id, @Param("deletedAt") Instant deletedAt);
}
