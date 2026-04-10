package com.example.catalog_service.application.service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.catalog_service.application.dto.CategoryDTO;
import com.example.catalog_service.domain.model.category.Category;
import com.example.catalog_service.domain.model.category.valueobject.CategoryDescription;
import com.example.catalog_service.domain.model.category.valueobject.CategoryId;
import com.example.catalog_service.domain.model.category.valueobject.CategoryName;
import com.example.catalog_service.domain.repository.CategoryRepository;
import com.example.catalog_service.exception.CategoryAlreadyExistsException;
import com.example.catalog_service.exception.CategoryNotFoundException;

@Service
@Transactional
public class CategoryApplicationService {

    private final CategoryRepository categoryRepository;

    public CategoryApplicationService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public CategoryDTO create(String name, String description, Long parentId, int sortOrder, Long userId) {
        CategoryName categoryName = CategoryName.of(name);

        if (categoryRepository.existsByName(categoryName)) {
            throw new CategoryAlreadyExistsException("Category with name '" + name + "' already exists");
        }

        Category category = Category.create(
            categoryName,
            CategoryDescription.of(description),
            parentId != null ? CategoryId.of(parentId) : null,
            sortOrder,
            userId
        );

        Category saved = categoryRepository.save(category);
        return toDTO(saved);
    }

    public CategoryDTO update(Long id, String name, String description, Long parentId, int sortOrder, Long userId) {
        Objects.requireNonNull(id, "id must not be null");
        CategoryId categoryId = CategoryId.of(id);
        CategoryName categoryName = CategoryName.of(name);

        Category category = categoryRepository.findById(categoryId)
            .orElseThrow(() -> new CategoryNotFoundException("Category not found with id: " + id));

        if (categoryRepository.existsByNameAndIdNot(categoryName, categoryId)) {
            throw new CategoryAlreadyExistsException("Category with name '" + name + "' already exists");
        }

        category.update(
            categoryName,
            CategoryDescription.of(description),
            parentId != null ? CategoryId.of(parentId) : null,
            sortOrder,
            userId
        );

        Category saved = categoryRepository.save(category);
        return toDTO(saved);
    }

    @Transactional(readOnly = true)
    public CategoryDTO getById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        Category category = categoryRepository.findById(CategoryId.of(id))
            .orElseThrow(() -> new CategoryNotFoundException("Category not found with id: " + id));
        return toDTO(category);
    }

    @Transactional(readOnly = true)
    public List<CategoryDTO> getAll() {
        return categoryRepository.findAll().stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CategoryDTO> getAllActive() {
        return categoryRepository.findAllActive().stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CategoryDTO> getByParentId(Long parentId) {
        return categoryRepository.findByParentId(parentId != null ? CategoryId.of(parentId) : null).stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    public void delete(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        CategoryId categoryId = CategoryId.of(id);
        if (categoryRepository.findById(categoryId).isEmpty()) {
            throw new CategoryNotFoundException("Category not found with id: " + id);
        }
        categoryRepository.deleteById(categoryId);
    }

    public CategoryDTO activate(Long id, Long userId) {
        Objects.requireNonNull(id, "id must not be null");
        Category category = categoryRepository.findById(CategoryId.of(id))
            .orElseThrow(() -> new CategoryNotFoundException("Category not found with id: " + id));
        category.activate(userId);
        Category saved = categoryRepository.save(category);
        return toDTO(saved);
    }

    public CategoryDTO deactivate(Long id, Long userId) {
        Objects.requireNonNull(id, "id must not be null");
        Category category = categoryRepository.findById(CategoryId.of(id))
            .orElseThrow(() -> new CategoryNotFoundException("Category not found with id: " + id));
        category.deactivate(userId);
        Category saved = categoryRepository.save(category);
        return toDTO(saved);
    }

    private CategoryDTO toDTO(Category category) {
        return CategoryDTO.builder()
            .id(category.getId().getValue())
            .name(category.getName().getValue())
            .description(category.getDescription() != null ? category.getDescription().getValue() : null)
            .parentId(category.getParentId() != null ? category.getParentId().getValue() : null)
            .active(category.isActive())
            .sortOrder(category.getSortOrder())
            .createdAt(category.getCreatedAt())
            .updatedAt(category.getUpdatedAt())
            .createdBy(category.getCreatedBy())
            .updatedBy(category.getUpdatedBy())
            .build();
    }
}
