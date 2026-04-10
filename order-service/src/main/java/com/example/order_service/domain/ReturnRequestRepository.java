package com.example.order_service.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    Page<ReturnRequest> findByUserId(Long userId, Pageable pageable);

    Optional<ReturnRequest> findByOrderId(Long orderId);

    /** Used to detect duplicate PENDING return requests for the same order. */
    List<ReturnRequest> findByOrderIdAndStatus(Long orderId, ReturnRequest.ReturnStatus status);
}
