package com.example.catalog_service.infrastructure.persistence.mapper;

import com.example.catalog_service.application.dto.VariantAttrDTO;
import com.example.catalog_service.application.dto.VariantDTO;
import com.example.catalog_service.domain.model.product.Variant;
import com.example.catalog_service.domain.model.product.VariantAttr;
import com.example.catalog_service.domain.model.product.valueobject.*;
import com.example.catalog_service.infrastructure.persistence.jpa.entity.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class VariantMapper {

    // === JPA Entity -> Domain Entity ===
    public Variant toDomain(VariantJpaEntity entity) {
        if (entity == null) return null;

        List<VariantAttr> attrs = entity.getAttrs().stream()
            .map(this::toVariantAttr)
            .toList();

        return Variant.builder()
            .id(VariantId.of(entity.getId()))
            .productId(entity.getProduct() != null ? ProductId.of(entity.getProduct().getId()) : null)
            .sku(Sku.of(entity.getSku()))
            .price(Money.of(entity.getPrice()))
            .cost(Money.of(entity.getCost()))
            .salePrice(Money.of(entity.getSalePrice()))
            .quantity(Quantity.of(entity.getQty() != null ? entity.getQty() : 0))
            .image(entity.getImg())
            .weight(entity.getWeight())
            .status(VariantStatus.fromString(entity.getStatus()))
            .version(entity.getVersion())
            .attrs(new ArrayList<>(attrs))
            .build();
    }

    // === Domain Entity -> JPA Entity ===
    public VariantJpaEntity toJpaEntity(Variant domain) {
        if (domain == null) return null;

        VariantJpaEntity entity = VariantJpaEntity.builder()
            .sku(domain.getSku().value())
            .price(domain.getPrice() != null ? domain.getPrice().amount() : null)
            .cost(domain.getCost() != null ? domain.getCost().amount() : null)
            .salePrice(domain.getSalePrice() != null ? domain.getSalePrice().amount() : null)
            .qty(domain.getQuantity().value())
            .img(domain.getImage())
            .weight(domain.getWeight())
            .status(domain.getStatus().name())
            .version(domain.getVersion())
            .build();

        if (domain.getId() != null) {
            entity.setId(domain.getId().value());
        }

        return entity;
    }

    // === Domain Entity -> DTO ===
    public VariantDTO toDTO(Variant domain) {
        if (domain == null) return null;

        List<VariantAttrDTO> attrDTOs = domain.getAttrs().stream()
            .map(this::toAttrDTO)
            .toList();

        return VariantDTO.builder()
            .id(domain.getId() != null ? domain.getId().value() : null)
            .prodId(domain.getProductId() != null ? domain.getProductId().value() : null)
            .sku(domain.getSku().value())
            .price(domain.getPrice() != null ? domain.getPrice().amount() : null)
            .salePrice(domain.getSalePrice() != null ? domain.getSalePrice().amount() : null)
            .cost(domain.getCost() != null ? domain.getCost().amount() : null)
            .qty(domain.getQuantity().value())
            .img(domain.getImage())
            .weight(domain.getWeight())
            .status(domain.getStatus().name())
            .attrs(attrDTOs)
            .build();
    }

    private VariantAttr toVariantAttr(VariantAttrJpaEntity entity) {
        return VariantAttr.builder()
            .id(entity.getId())
            .attrId(entity.getAttr().getId())
            .attrCode(entity.getAttr().getCode())
            .attrName(entity.getAttr().getName())
            .valId(entity.getAttrVal() != null ? entity.getAttrVal().getId() : null)
            .valText(entity.getDisplayValue())
            .build();
    }

    private VariantAttrDTO toAttrDTO(VariantAttr attr) {
        return VariantAttrDTO.builder()
            .attrId(attr.getAttrId())
            .attrCode(attr.getAttrCode())
            .attrName(attr.getAttrName())
            .valId(attr.getValId())
            .val(attr.getDisplayValue())
            .build();
    }
}
