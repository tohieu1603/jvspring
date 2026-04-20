package com.example.order_service.infrastructure.persistence.jpa.repository;

import com.example.order_service.infrastructure.persistence.jpa.entity.IdempotencyJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface IdempotencyJpaRepository extends JpaRepository<IdempotencyJpaEntity, String> {

    @Modifying
    @Query("DELETE FROM IdempotencyJpaEntity r WHERE r.expiresAt < :now")
    int deleteExpiredRecords(@Param("now") LocalDateTime now);
}
