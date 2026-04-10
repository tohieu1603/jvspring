package com.example.analytics_service.repository;

import com.example.analytics_service.entity.EventJpaEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface EventJpaRepository extends JpaRepository<EventJpaEntity, Long> {

    long countByEventTypeAndCreatedAtBetween(String eventType, Instant from, Instant to);

    Page<EventJpaEntity> findByEventTypeAndCreatedAtBetween(String eventType, Instant from, Instant to, Pageable pageable);

    Page<EventJpaEntity> findByCreatedAtBetween(Instant from, Instant to, Pageable pageable);

    @Query("SELECT e.referenceId, COUNT(e) FROM EventJpaEntity e " +
           "WHERE e.eventType = 'PRODUCT_VIEW' AND e.createdAt BETWEEN :from AND :to " +
           "GROUP BY e.referenceId ORDER BY COUNT(e) DESC")
    List<Object[]> findTopProductIds(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    @Query("SELECT COUNT(e) FROM EventJpaEntity e " +
           "WHERE e.eventType = 'ORDER_PLACED' AND e.referenceId = :productId " +
           "AND e.createdAt BETWEEN :from AND :to")
    long countOrdersByProductId(@Param("productId") String productId,
                                @Param("from") Instant from,
                                @Param("to") Instant to);

    @Query("SELECT COUNT(DISTINCT e.userId) FROM EventJpaEntity e " +
           "WHERE e.eventType = 'ORDER_PLACED' AND e.createdAt BETWEEN :from AND :to AND e.userId IS NOT NULL")
    long countDistinctActiveUsers(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT e.metadata FROM EventJpaEntity e " +
           "WHERE e.eventType = 'PAYMENT_COMPLETED' AND e.createdAt BETWEEN :from AND :to")
    List<String> findPaymentMetadataBetween(@Param("from") Instant from, @Param("to") Instant to);
}
