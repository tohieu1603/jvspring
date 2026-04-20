package com.example.order_service.infrastructure.persistence.jpa.repository;

import com.example.order_service.domain.model.order.ReturnRequest.ReturnStatus;
import com.example.order_service.infrastructure.persistence.jpa.entity.ReturnRequestJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReturnRequestJpaRepository extends JpaRepository<ReturnRequestJpaEntity, Long> {

    Page<ReturnRequestJpaEntity> findByUserId(Long userId, Pageable pageable);

    Optional<ReturnRequestJpaEntity> findByOrderId(Long orderId);

    List<ReturnRequestJpaEntity> findByOrderIdAndStatus(Long orderId, ReturnStatus status);
}
