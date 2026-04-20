package com.example.order_service.infrastructure.persistence.jpa.repository;

import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.infrastructure.persistence.jpa.entity.OrderJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderJpaRepository extends JpaRepository<OrderJpaEntity, Long> {

    @Query("SELECT o.id FROM OrderJpaEntity o WHERE o.userId = :userId")
    Page<Long> findOrderIdsByUserId(@Param("userId") Long userId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrderJpaEntity o WHERE o.id = :id")
    Optional<OrderJpaEntity> findByIdWithLock(@Param("id") Long id);

    @Query("SELECT o.id FROM OrderJpaEntity o WHERE o.userId = :userId AND o.status = :status")
    Page<Long> findOrderIdsByUserIdAndStatus(
            @Param("userId") Long userId,
            @Param("status") OrderStatus status,
            Pageable pageable);

    @Query("SELECT COUNT(o) > 0 FROM OrderJpaEntity o JOIN o.items i " +
           "WHERE o.userId = :userId AND i.productId = :productId AND o.status IN :statuses")
    boolean existsByUserIdAndProductIdAndStatusIn(
            @Param("userId") Long userId,
            @Param("productId") Long productId,
            @Param("statuses") Collection<OrderStatus> statuses);

    @Query("SELECT o.id FROM OrderJpaEntity o WHERE o.userId = :userId AND o.id < :cursor ORDER BY o.id DESC")
    List<Long> findIdsByUserIdAfterCursor(
            @Param("userId") Long userId,
            @Param("cursor") Long cursor,
            Pageable limit);

    @Query("SELECT DISTINCT o FROM OrderJpaEntity o LEFT JOIN FETCH o.items WHERE o.id IN :ids ORDER BY o.id DESC")
    List<OrderJpaEntity> findAllByIdsWithItems(@Param("ids") List<Long> ids);
}
