package com.example.shipping_service.repository;

import com.example.shipping_service.entity.ShipmentJpaEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShipmentJpaRepository extends JpaRepository<ShipmentJpaEntity, Long> {

    Optional<ShipmentJpaEntity> findByOrderId(String orderId);

    List<ShipmentJpaEntity> findByUserId(Long userId);

    Page<ShipmentJpaEntity> findByStatus(String status, Pageable pageable);

    Optional<ShipmentJpaEntity> findByTrackingNumber(String trackingNumber);
}
