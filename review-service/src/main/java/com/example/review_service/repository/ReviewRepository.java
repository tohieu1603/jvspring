package com.example.review_service.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.review_service.entity.ReviewJpaEntity;

import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<ReviewJpaEntity, Long> {

    boolean existsByProductIdAndUserId(String productId, Long userId);

    Page<ReviewJpaEntity> findByProductId(String productId, Pageable pageable);

    Page<ReviewJpaEntity> findByProductIdAndStatus(String productId, String status, Pageable pageable);

    Page<ReviewJpaEntity> findByUserId(Long userId, Pageable pageable);

    Optional<ReviewJpaEntity> findByProductIdAndUserId(String productId, Long userId);

    @Query("SELECT COUNT(r) FROM ReviewJpaEntity r WHERE r.productId = :productId")
    long countByProductId(@Param("productId") String productId);

    @Query("SELECT AVG(r.rating) FROM ReviewJpaEntity r WHERE r.productId = :productId")
    Double findAverageRatingByProductId(@Param("productId") String productId);

    @Query("SELECT r.rating, COUNT(r) FROM ReviewJpaEntity r WHERE r.productId = :productId AND r.status = 'APPROVED' GROUP BY r.rating")
    java.util.List<Object[]> findRatingDistributionByProductId(@Param("productId") String productId);

    /**
     * Bulk-hides all reviews for a deleted product.
     * Called when a ProductDeletedEvent is received or triggered manually.
     */
    @Modifying
    @Query("UPDATE ReviewJpaEntity r SET r.status = 'HIDDEN' WHERE r.productId = :productId AND r.status <> 'HIDDEN'")
    int deactivateReviewsByProductId(@Param("productId") String productId);
}
