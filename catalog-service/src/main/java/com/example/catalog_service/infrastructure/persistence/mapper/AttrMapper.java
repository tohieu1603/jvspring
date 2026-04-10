package com.example.catalog_service.infrastructure.persistence.mapper;

import com.example.catalog_service.application.dto.AttrDTO;
import com.example.catalog_service.application.dto.AttrValDTO;
import com.example.catalog_service.domain.model.attribute.Attr;
import com.example.catalog_service.domain.model.attribute.AttrVal;
import com.example.catalog_service.domain.model.attribute.valueobject.AttrId;
import com.example.catalog_service.domain.model.attribute.valueobject.AttrType;
import com.example.catalog_service.infrastructure.persistence.jpa.entity.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class AttrMapper {

    // === JPA Entity -> Domain Entity ===
    public Attr toDomain(AttrJpaEntity entity) {
        if (entity == null) return null;

        List<AttrVal> values = entity.getValues().stream()
            .map(this::toAttrVal)
            .toList();

        return Attr.builder()
            .id(AttrId.of(entity.getId()))
            .code(entity.getCode())
            .name(entity.getName())
            .type(AttrType.fromString(entity.getType()))
            .sortOrder(entity.getSortOrder())
            .values(new ArrayList<>(values))
            .build();
    }

    // === Domain Entity -> JPA Entity ===
    public AttrJpaEntity toJpaEntity(Attr domain) {
        if (domain == null) return null;

        AttrJpaEntity entity = AttrJpaEntity.builder()
            .code(domain.getCode())
            .name(domain.getName())
            .type(domain.getType().name())
            .sortOrder(domain.getSortOrder())
            .build();

        if (domain.getId() != null) {
            entity.setId(domain.getId().value());
        }

        // Map values
        for (AttrVal v : domain.getValues()) {
            AttrValJpaEntity valEntity = toAttrValJpaEntity(v);
            entity.addValue(valEntity);
        }

        return entity;
    }

    // === Domain Entity -> DTO ===
    public AttrDTO toDTO(Attr domain) {
        if (domain == null) return null;

        List<AttrValDTO> valueDTOs = domain.getValues().stream()
            .map(this::toAttrValDTO)
            .toList();

        return AttrDTO.builder()
            .id(domain.getId() != null ? domain.getId().value() : null)
            .code(domain.getCode())
            .name(domain.getName())
            .type(domain.getType().name())
            .values(valueDTOs)
            .build();
    }

    private AttrVal toAttrVal(AttrValJpaEntity entity) {
        return AttrVal.builder()
            .id(entity.getId())
            .attrId(entity.getAttr().getId())
            .val(entity.getVal())
            .code(entity.getCode())
            .sortOrder(entity.getSortOrder())
            .build();
    }

    private AttrValJpaEntity toAttrValJpaEntity(AttrVal domain) {
        AttrValJpaEntity entity = AttrValJpaEntity.builder()
            .val(domain.getVal())
            .code(domain.getCode())
            .sortOrder(domain.getSortOrder())
            .build();

        if (domain.getId() != null) {
            entity.setId(domain.getId());
        }

        return entity;
    }

    private AttrValDTO toAttrValDTO(AttrVal domain) {
        return AttrValDTO.builder()
            .id(domain.getId())
            .val(domain.getVal())
            .code(domain.getCode())
            .build();
    }
}
