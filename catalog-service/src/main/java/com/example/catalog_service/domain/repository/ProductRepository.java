package com.example.catalog_service.domain.repository;

import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.model.product.valueobject.ProductId;
import com.example.catalog_service.domain.model.product.valueobject.Slug;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * Domain repository interface for Product aggregate.
 */
public interface ProductRepository {

    Product save(Product product);

    Optional<Product> findById(ProductId id);

    Optional<Product> findBySlug(Slug slug);

    Page<Product> findAll(Pageable pageable);

    Page<Product> findByCategory(Long categoryId, Pageable pageable);

    Page<Product> search(String query, Pageable pageable);

    List<Product> findByIds(List<ProductId> ids);

    boolean existsById(ProductId id);

    boolean existsBySlug(Slug slug);

    void delete(ProductId id);

    Optional<Product> findByIdWithLock(ProductId id);

    /**
     * Cursor pagination: sản phẩm ACTIVE có id &gt; cursor, ordered by id ASC.
     * Returns at most {@code limit + 1} items để caller detect hasNext.
     */
    List<Product> findActiveAfterCursor(Long cursor, int limit);
}
