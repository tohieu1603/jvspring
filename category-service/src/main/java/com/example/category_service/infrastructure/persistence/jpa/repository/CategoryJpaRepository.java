package com.example.category_service.infrastructure.persistence.jpa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.category_service.infrastructure.persistence.jpa.entity.CategoryJpaEntity;

@Repository
public interface CategoryJpaRepository extends JpaRepository<CategoryJpaEntity, Long> {

    Optional<CategoryJpaEntity> findByName(String name);

    List<CategoryJpaEntity> findByActiveTrue();

    List<CategoryJpaEntity> findByParentId(Long parentId);

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
