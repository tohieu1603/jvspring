package com.example.category_service.domain.model.category;

import java.time.Instant;

import com.example.category_service.domain.model.category.valueobject.CategoryDescription;
import com.example.category_service.domain.model.category.valueobject.CategoryId;
import com.example.category_service.domain.model.category.valueobject.CategoryName;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/**
 * Category Aggregate Root
 */
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(of = {"id", "name", "active"})
public class Category {

    @EqualsAndHashCode.Include
    private CategoryId id;
    private CategoryName name;
    private CategoryDescription description;
    private CategoryId parentId;
    private boolean active;
    private int sortOrder;
    private Instant createdAt;
    private Instant updatedAt;
    private Long createdBy;
    private Long updatedBy;

    private Category() {}

    /**
     * Factory method: Create new category
     */
    public static Category create(
        CategoryName name,
        CategoryDescription description,
        CategoryId parentId,
        int sortOrder,
        Long createdBy
    ) {
        Category category = new Category();
        category.name = name;
        category.description = description;
        category.parentId = parentId;
        category.active = true;
        category.sortOrder = sortOrder;
        category.createdAt = Instant.now();
        category.updatedAt = Instant.now();
        category.createdBy = createdBy;
        category.updatedBy = createdBy;
        return category;
    }

    /**
     * Factory method: Reconstitute from persistence
     */
    public static Category reconstitute(
        CategoryId id,
        CategoryName name,
        CategoryDescription description,
        CategoryId parentId,
        boolean active,
        int sortOrder,
        Instant createdAt,
        Instant updatedAt,
        Long createdBy,
        Long updatedBy
    ) {
        Category category = new Category();
        category.id = id;
        category.name = name;
        category.description = description;
        category.parentId = parentId;
        category.active = active;
        category.sortOrder = sortOrder;
        category.createdAt = createdAt;
        category.updatedAt = updatedAt;
        category.createdBy = createdBy;
        category.updatedBy = updatedBy;
        return category;
    }

    public void update(CategoryName name, CategoryDescription description, CategoryId parentId, int sortOrder, Long updatedBy) {
        this.name = name;
        this.description = description;
        this.parentId = parentId;
        this.sortOrder = sortOrder;
        this.updatedAt = Instant.now();
        this.updatedBy = updatedBy;
    }

    public void activate(Long updatedBy) {
        this.active = true;
        this.updatedAt = Instant.now();
        this.updatedBy = updatedBy;
    }

    public void deactivate(Long updatedBy) {
        this.active = false;
        this.updatedAt = Instant.now();
        this.updatedBy = updatedBy;
    }

    public void setId(CategoryId id) {
        if (this.id != null) {
            throw new IllegalStateException("Category ID is already set");
        }
        this.id = id;
    }
}
