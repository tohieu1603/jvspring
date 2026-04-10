package com.example.catalog_service.infrastructure.persistence;

import com.example.catalog_service.domain.model.product.Variant;
import com.example.catalog_service.domain.model.product.VariantAttr;
import com.example.catalog_service.domain.model.product.valueobject.ProductId;
import com.example.catalog_service.domain.model.product.valueobject.Sku;
import com.example.catalog_service.domain.model.product.valueobject.VariantId;
import com.example.catalog_service.domain.repository.VariantRepository;
import com.example.catalog_service.infrastructure.persistence.jpa.entity.AttrJpaEntity;
import com.example.catalog_service.infrastructure.persistence.jpa.entity.AttrValJpaEntity;
import com.example.catalog_service.infrastructure.persistence.jpa.entity.ProductJpaEntity;
import com.example.catalog_service.infrastructure.persistence.jpa.entity.VariantAttrJpaEntity;
import com.example.catalog_service.infrastructure.persistence.jpa.entity.VariantJpaEntity;
import com.example.catalog_service.infrastructure.persistence.jpa.repository.AttrJpaRepository;
import com.example.catalog_service.infrastructure.persistence.jpa.repository.AttrValJpaRepository;
import com.example.catalog_service.infrastructure.persistence.jpa.repository.ProductJpaRepository;
import com.example.catalog_service.infrastructure.persistence.jpa.repository.VariantJpaRepository;
import com.example.catalog_service.infrastructure.persistence.mapper.VariantMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class VariantRepositoryImpl implements VariantRepository {

    private final VariantJpaRepository jpaRepository;
    private final ProductJpaRepository productJpaRepository;
    private final AttrJpaRepository attrJpaRepository;
    private final AttrValJpaRepository attrValJpaRepository;
    private final VariantMapper mapper;

    @Override
    public Variant save(Variant variant) {
        VariantJpaEntity entity = mapper.toJpaEntity(variant);

        // Set product reference (required by JPA @ManyToOne, non-nullable)
        if (variant.getProductId() != null) {
            ProductJpaEntity product = productJpaRepository.getReferenceById(variant.getProductId().value());
            entity.setProduct(product);
        }

        // Map domain attrs -> JPA attr entities so they are persisted via CascadeType.ALL
        if (variant.getAttrs() != null) {
            for (VariantAttr domainAttr : variant.getAttrs()) {
                AttrJpaEntity attrRef = attrJpaRepository.getReferenceById(domainAttr.getAttrId());

                AttrValJpaEntity attrValRef = null;
                if (domainAttr.getValId() != null) {
                    attrValRef = attrValJpaRepository.getReferenceById(domainAttr.getValId());
                }

                VariantAttrJpaEntity attrEntity = VariantAttrJpaEntity.builder()
                    .attr(attrRef)
                    .attrVal(attrValRef)
                    .valText(domainAttr.getValText())
                    .build();

                entity.addAttr(attrEntity);
            }
        }

        VariantJpaEntity saved = jpaRepository.save(entity);

        // Reload with attrs eagerly fetched so the returned domain object is fully populated
        return jpaRepository.findByIdWithAttrs(saved.getId())
            .map(mapper::toDomain)
            .orElseGet(() -> mapper.toDomain(saved));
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
    public void softDelete(VariantId id) {
        // Set status INACTIVE and record deletion timestamp without physical removal
        jpaRepository.softDeleteById(id.value(), Instant.now());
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
