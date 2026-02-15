package com.example.category_service.infrastructure.persistence.mapper;

import org.springframework.stereotype.Component;

import com.example.category_service.domain.model.category.Category;
import com.example.category_service.domain.model.category.valueobject.CategoryDescription;
import com.example.category_service.domain.model.category.valueobject.CategoryId;
import com.example.category_service.domain.model.category.valueobject.CategoryName;
import com.example.category_service.infrastructure.persistence.jpa.entity.CategoryJpaEntity;

@Component
public class CategoryMapper {

    public Category toDomain(CategoryJpaEntity entity) {
        if (entity == null) return null;

        return Category.reconstitute(
            CategoryId.of(entity.getId()),
            CategoryName.of(entity.getName()),
            CategoryDescription.of(entity.getDescription()),
            entity.getParentId() != null ? CategoryId.of(entity.getParentId()) : null,
            entity.getActive(),
            entity.getSortOrder(),
            entity.getCreatedAt(),
            entity.getUpdatedAt(),
            entity.getCreatedBy(),
            entity.getUpdatedBy()
        );
    }

    public CategoryJpaEntity toEntity(Category domain) {
        if (domain == null) return null;

        return CategoryJpaEntity.builder()
            .id(domain.getId() != null ? domain.getId().getValue() : null)
            .name(domain.getName().getValue())
            .description(domain.getDescription() != null ? domain.getDescription().getValue() : null)
            .parentId(domain.getParentId() != null ? domain.getParentId().getValue() : null)
            .active(domain.isActive())
            .sortOrder(domain.getSortOrder())
            .createdAt(domain.getCreatedAt())
            .updatedAt(domain.getUpdatedAt())
            .createdBy(domain.getCreatedBy())
            .updatedBy(domain.getUpdatedBy())
            .build();
    }
}
