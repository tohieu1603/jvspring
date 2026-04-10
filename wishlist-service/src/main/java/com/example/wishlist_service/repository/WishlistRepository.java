package com.example.wishlist_service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.example.wishlist_service.entity.WishlistItemJpaEntity;

@Repository
public interface WishlistRepository extends JpaRepository<WishlistItemJpaEntity, Long> {

    Page<WishlistItemJpaEntity> findByUserId(Long userId, Pageable pageable);

    Optional<WishlistItemJpaEntity> findByUserIdAndProductId(Long userId, String productId);

    boolean existsByUserIdAndProductId(Long userId, String productId);

    @Modifying
    @Transactional
    void deleteByUserIdAndProductId(Long userId, String productId);

    /** Removes all wishlist entries referencing a specific product (e.g., after product deletion event). */
    @Modifying
    @Transactional
    void deleteByProductId(String productId);

    /** Finds all wishlist items across all users that reference a specific product. */
    List<WishlistItemJpaEntity> findByProductId(String productId);

    long countByUserId(Long userId);
}
