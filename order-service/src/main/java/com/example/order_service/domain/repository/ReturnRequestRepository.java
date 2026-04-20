package com.example.order_service.domain.repository;

import com.example.order_service.domain.model.order.ReturnRequest;
import com.example.order_service.domain.model.order.ReturnRequest.ReturnStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface ReturnRequestRepository {

    ReturnRequest save(ReturnRequest returnRequest);

    Optional<ReturnRequest> findById(Long id);

    Optional<ReturnRequest> findByOrderId(Long orderId);

    Page<ReturnRequest> findByUserId(Long userId, Pageable pageable);

    List<ReturnRequest> findByOrderIdAndStatus(Long orderId, ReturnStatus status);
}
