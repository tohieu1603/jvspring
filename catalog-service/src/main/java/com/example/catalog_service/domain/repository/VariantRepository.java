package com.example.catalog_service.domain.repository;

import com.example.catalog_service.domain.model.product.Variant;
import com.example.catalog_service.domain.model.product.valueobject.ProductId;
import com.example.catalog_service.domain.model.product.valueobject.Sku;
import com.example.catalog_service.domain.model.product.valueobject.VariantId;

import java.util.List;
import java.util.Optional;

/**
 * Domain repository interface for Variant entity.
 */
public interface VariantRepository {

    Variant save(Variant variant);

    Optional<Variant> findById(VariantId id);

    Optional<Variant> findBySku(Sku sku);

    List<Variant> findByProductId(ProductId productId);

    List<Variant> findBySkusWithLock(List<Sku> skus);

    boolean existsById(VariantId id);

    boolean existsBySku(Sku sku);

    void delete(VariantId id);

    /** Soft-delete: set status to INACTIVE and record deletedAt. */
    void softDelete(VariantId id);

    Optional<Variant> findByIdWithLock(VariantId id);

    List<Variant> findLowStock(int threshold);
}
