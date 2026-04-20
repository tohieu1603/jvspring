package com.example.catalog_service.infrastructure.persistence.jpa.repository;

import com.example.catalog_service.infrastructure.persistence.jpa.entity.ProductJpaEntity;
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

    /**
     * Cursor pagination STEP 1 — lấy IDs của page (SQL-side pagination, không JOIN FETCH).
     * Phải tách 2 bước vì JOIN FETCH + Pageable với collection sẽ gây Hibernate HHH000104
     * (load all + paginate in memory, phá hiệu năng).
     */
    @Query("SELECT p.id FROM ProductJpaEntity p WHERE p.status = 'ACTIVE' AND p.id > :cursor ORDER BY p.id ASC")
    List<Long> findActiveIdsAfterCursor(@Param("cursor") Long cursor, Pageable limit);

    /**
     * Cursor pagination STEP 1 (by category).
     */
    @Query("SELECT p.id FROM ProductJpaEntity p WHERE p.catId = :catId AND p.status = 'ACTIVE' AND p.id > :cursor ORDER BY p.id ASC")
    List<Long> findIdsByCatAfterCursor(
            @Param("catId") Long catId,
            @Param("cursor") Long cursor,
            Pageable limit);

    /**
     * Cursor pagination STEP 2 — load products với variants bằng JOIN FETCH theo IDs đã paginate.
     * Không có Pageable nên JOIN FETCH an toàn (tránh N+1 khi map sang DTO).
     */
    @Query("SELECT DISTINCT p FROM ProductJpaEntity p LEFT JOIN FETCH p.variants WHERE p.id IN :ids ORDER BY p.id ASC")
    List<ProductJpaEntity> findAllByIdsWithVariants(@Param("ids") List<Long> ids);
}
