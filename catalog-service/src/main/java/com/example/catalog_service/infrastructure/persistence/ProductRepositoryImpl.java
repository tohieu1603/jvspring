package com.example.catalog_service.infrastructure.persistence;

import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.model.product.valueobject.ProductId;
import com.example.catalog_service.domain.model.product.valueobject.Slug;
import com.example.catalog_service.domain.repository.ProductRepository;
import com.example.catalog_service.infrastructure.persistence.jpa.entity.ProductJpaEntity;
import com.example.catalog_service.infrastructure.persistence.jpa.repository.ProductJpaRepository;
import com.example.catalog_service.infrastructure.persistence.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ProductRepositoryImpl implements ProductRepository {

    private final ProductJpaRepository jpaRepository;
    private final ProductMapper mapper;

    @Override
    public Product save(Product product) {
        ProductJpaEntity entity = mapper.toJpaEntity(product);
        ProductJpaEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Product> findById(ProductId id) {
        return jpaRepository.findByIdWithVariants(id.value())
            .map(mapper::toDomain);
    }

    @Override
    public Optional<Product> findBySlug(Slug slug) {
        return jpaRepository.findBySlugWithVariants(slug.value())
            .map(mapper::toDomain);
    }

    @Override
    public Page<Product> findAll(Pageable pageable) {
        return jpaRepository.findActive(pageable)
            .map(mapper::toDomain);
    }

    @Override
    public Page<Product> findByCategory(Long categoryId, Pageable pageable) {
        return jpaRepository.findByCat(categoryId, pageable)
            .map(mapper::toDomain);
    }

    @Override
    public Page<Product> search(String query, Pageable pageable) {
        return jpaRepository.search(query, pageable)
            .map(mapper::toDomain);
    }

    @Override
    public List<Product> findByIds(List<ProductId> ids) {
        List<Long> longIds = ids.stream().map(ProductId::value).toList();
        return jpaRepository.findAllById(longIds).stream()
            .map(mapper::toDomain)
            .toList();
    }

    @Override
    public boolean existsById(ProductId id) {
        return jpaRepository.existsById(id.value());
    }

    @Override
    public boolean existsBySlug(Slug slug) {
        return jpaRepository.existsBySlug(slug.value());
    }

    @Override
    public void delete(ProductId id) {
        jpaRepository.deleteById(id.value());
    }

    @Override
    public Optional<Product> findByIdWithLock(ProductId id) {
        return jpaRepository.findByIdWithLock(id.value())
            .map(mapper::toDomain);
    }

    @Override
    public List<Product> findActiveAfterCursor(Long cursor, int limit) {
        // 2-step query tránh N+1 trên variants collection:
        // Step 1: lấy IDs paginated (SQL-side pagination, không JOIN FETCH)
        long safeCursor = cursor != null ? cursor : 0L;
        List<Long> ids = jpaRepository.findActiveIdsAfterCursor(safeCursor, PageRequest.ofSize(limit + 1));

        if (ids.isEmpty()) return List.of();

        // Step 2: JOIN FETCH variants theo IDs (không Pageable → JOIN FETCH an toàn)
        return jpaRepository.findAllByIdsWithVariants(ids).stream()
            .map(mapper::toDomain)
            .toList();
    }
}
