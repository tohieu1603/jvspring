package com.example.product_service.infrastructure.persistence;

import com.example.product_service.domain.model.product.Variant;
import com.example.product_service.domain.model.product.valueobject.ProductId;
import com.example.product_service.domain.model.product.valueobject.Sku;
import com.example.product_service.domain.model.product.valueobject.VariantId;
import com.example.product_service.domain.repository.VariantRepository;
import com.example.product_service.infrastructure.persistence.jpa.entity.VariantJpaEntity;
import com.example.product_service.infrastructure.persistence.jpa.repository.VariantJpaRepository;
import com.example.product_service.infrastructure.persistence.mapper.VariantMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class VariantRepositoryImpl implements VariantRepository {

    private final VariantJpaRepository jpaRepository;
    private final VariantMapper mapper;

    @Override
    public Variant save(Variant variant) {
        VariantJpaEntity entity = mapper.toJpaEntity(variant);
        VariantJpaEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Variant> findById(VariantId id) {
        return jpaRepository.findByIdWithAttrs(id.value())
            .map(mapper::toDomain);
    }

    @Override
    public Optional<Variant> findBySku(Sku sku) {
        return jpaRepository.findBySkuWithAttrs(sku.value())
            .map(mapper::toDomain);
    }

    @Override
    public List<Variant> findByProductId(ProductId productId) {
        return jpaRepository.findByProdId(productId.value()).stream()
            .map(mapper::toDomain)
            .toList();
    }

    @Override
    public List<Variant> findBySkusWithLock(List<Sku> skus) {
        List<String> skuValues = skus.stream().map(Sku::value).toList();
        return jpaRepository.findBySkuInWithLock(skuValues).stream()
            .map(mapper::toDomain)
            .toList();
    }

    @Override
    public boolean existsById(VariantId id) {
        return jpaRepository.existsById(id.value());
    }

    @Override
    public boolean existsBySku(Sku sku) {
        return jpaRepository.existsBySku(sku.value());
    }

    @Override
    public void delete(VariantId id) {
        jpaRepository.deleteById(id.value());
    }

    @Override
    public Optional<Variant> findByIdWithLock(VariantId id) {
        return jpaRepository.findByIdWithLock(id.value())
            .map(mapper::toDomain);
    }

    @Override
    public List<Variant> findLowStock(int threshold) {
        return jpaRepository.findLowStock(threshold).stream()
            .map(mapper::toDomain)
            .toList();
    }
}
