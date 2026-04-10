package com.example.cart_service.infrastructure.persistence;

import com.example.cart_service.domain.CartItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByUserId(Long userId);

    Optional<CartItem> findByUserIdAndProductId(Long userId, Long productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CartItem c WHERE c.userId = :userId AND c.productId = :productId")
    Optional<CartItem> findByUserIdAndProductIdWithLock(
            @Param("userId") Long userId,
            @Param("productId") Long productId);

    @Modifying
    @Query("DELETE FROM CartItem c WHERE c.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM CartItem c WHERE c.userId = :userId AND c.productId = :productId")
    void deleteByUserIdAndProductId(@Param("userId") Long userId, @Param("productId") Long productId);

    @Query("SELECT COUNT(c) FROM CartItem c WHERE c.userId = :userId")
    int countByUserId(@Param("userId") Long userId);

    /**
     * Count with PESSIMISTIC_WRITE lock — used inside an already-locked transaction
     * to prevent the race condition where two concurrent addToCart calls both read
     * the pre-insert count and both slip past the maxCartItems guard.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT COUNT(c) FROM CartItem c WHERE c.userId = :userId")
    int countByUserIdWithLock(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(c.quantity * c.unitPrice), 0) FROM CartItem c WHERE c.userId = :userId")
    java.math.BigDecimal calculateTotalByUserId(@Param("userId") Long userId);

    /**
     * Bulk-deletes all cart items referencing a specific product across all users.
     * Called when a product is deleted or deactivated (catalog event).
     */
    @Modifying
    @Query("DELETE FROM CartItem c WHERE c.productId = :productId")
    int deleteByProductId(@Param("productId") Long productId);

    // --- Variant-based queries (primary keys going forward) ---

    Optional<CartItem> findByUserIdAndVariantId(Long userId, Long variantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CartItem c WHERE c.userId = :userId AND c.variantId = :variantId")
    Optional<CartItem> findByUserIdAndVariantIdWithLock(
            @Param("userId") Long userId,
            @Param("variantId") Long variantId);

    @Modifying
    @Query("DELETE FROM CartItem c WHERE c.userId = :userId AND c.variantId = :variantId")
    void deleteByUserIdAndVariantId(@Param("userId") Long userId, @Param("variantId") Long variantId);
}
