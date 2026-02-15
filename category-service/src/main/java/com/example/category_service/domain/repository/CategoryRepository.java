package com.example.category_service.domain.repository;

import java.util.List;
import java.util.Optional;

import com.example.category_service.domain.model.category.Category;
import com.example.category_service.domain.model.category.valueobject.CategoryId;
import com.example.category_service.domain.model.category.valueobject.CategoryName;

/**
 * Category Repository - Domain contract
 */
public interface CategoryRepository {

    Category save(Category category);

    Optional<Category> findById(CategoryId id);

    Optional<Category> findByName(CategoryName name);

    List<Category> findAll();

    List<Category> findAllActive();

    List<Category> findByParentId(CategoryId parentId);

    boolean existsByName(CategoryName name);

    boolean existsByNameAndIdNot(CategoryName name, CategoryId id);

    void deleteById(CategoryId id);

    long count();

    List<Category> findByIds(List<CategoryId> ids);
}
