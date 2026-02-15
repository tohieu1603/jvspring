package com.example.category_service.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;

import com.example.category_service.domain.model.category.Category;
import com.example.category_service.domain.model.category.valueobject.CategoryId;
import com.example.category_service.domain.model.category.valueobject.CategoryName;
import com.example.category_service.domain.repository.CategoryRepository;
import com.example.category_service.infrastructure.persistence.jpa.entity.CategoryJpaEntity;
import com.example.category_service.infrastructure.persistence.jpa.repository.CategoryJpaRepository;
import com.example.category_service.infrastructure.persistence.mapper.CategoryMapper;

@Repository
public class CategoryRepositoryImpl implements CategoryRepository {

    private final CategoryJpaRepository jpaRepository;
    private final CategoryMapper mapper;

    public CategoryRepositoryImpl(CategoryJpaRepository jpaRepository, CategoryMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Category save(Category category) {
        CategoryJpaEntity entity = mapper.toEntity(category);
        CategoryJpaEntity saved = jpaRepository.save(entity);

        if (category.getId() == null) {
            category.setId(CategoryId.of(saved.getId()));
        }
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Category> findById(CategoryId id) {
        return jpaRepository.findById(id.getValue()).map(mapper::toDomain);
    }

    @Override
    public Optional<Category> findByName(CategoryName name) {
        return jpaRepository.findByName(name.getValue()).map(mapper::toDomain);
    }

    @Override
    public List<Category> findAll() {
        return jpaRepository.findAll().stream()
            .map(mapper::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    public List<Category> findAllActive() {
        return jpaRepository.findByActiveTrue().stream()
            .map(mapper::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    public List<Category> findByParentId(CategoryId parentId) {
        return jpaRepository.findByParentId(parentId != null ? parentId.getValue() : null).stream()
            .map(mapper::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    public boolean existsByName(CategoryName name) {
        return jpaRepository.existsByName(name.getValue());
    }

    @Override
    public boolean existsByNameAndIdNot(CategoryName name, CategoryId id) {
        return jpaRepository.existsByNameAndIdNot(name.getValue(), id.getValue());
    }

    @Override
    public void deleteById(CategoryId id) {
        jpaRepository.deleteById(id.getValue());
    }

    @Override
    public long count() {
        return jpaRepository.count();
    }

    @Override
    public List<Category> findByIds(List<CategoryId> ids) {
        List<Long> longIds = ids.stream().map(CategoryId::getValue).toList();
        return jpaRepository.findAllById(longIds).stream()
            .map(mapper::toDomain)
            .toList();
    }
}
