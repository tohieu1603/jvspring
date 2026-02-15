package com.example.product_service.infrastructure.persistence.jpa.repository;

import com.example.product_service.infrastructure.persistence.jpa.entity.ProductJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductJpaRepository extends JpaRepository<ProductJpaEntity, Long> {

    Optional<ProductJpaEntity> findBySlug(String slug);

    boolean existsBySlug(String slug);

    @Query("SELECT p FROM ProductJpaEntity p WHERE p.status = 'ACTIVE'")
    Page<ProductJpaEntity> findActive(Pageable pageable);

    @Query("SELECT p FROM ProductJpaEntity p WHERE p.catId = :catId AND p.status = 'ACTIVE'")
    Page<ProductJpaEntity> findByCat(@Param("catId") Long catId, Pageable pageable);

    @Query("SELECT p FROM ProductJpaEntity p WHERE p.status = 'ACTIVE' AND " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(p.desc) LIKE LOWER(CONCAT('%', :q, '%')))")
    Page<ProductJpaEntity> search(@Param("q") String query, Pageable pageable);

    @Query("SELECT p FROM ProductJpaEntity p WHERE p.brand = :brand AND p.status = 'ACTIVE'")
    Page<ProductJpaEntity> findByBrand(@Param("brand") String brand, Pageable pageable);

    @Query("SELECT p FROM ProductJpaEntity p LEFT JOIN FETCH p.variants WHERE p.id = :id")
    Optional<ProductJpaEntity> findByIdWithVariants(@Param("id") Long id);

    @Query("SELECT p FROM ProductJpaEntity p LEFT JOIN FETCH p.variants WHERE p.slug = :slug")
    Optional<ProductJpaEntity> findBySlugWithVariants(@Param("slug") String slug);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ProductJpaEntity p WHERE p.id = :id")
    Optional<ProductJpaEntity> findByIdWithLock(@Param("id") Long id);

    List<ProductJpaEntity> findByIdIn(List<Long> ids);
}
