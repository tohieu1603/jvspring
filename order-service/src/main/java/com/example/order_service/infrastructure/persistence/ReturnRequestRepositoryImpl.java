package com.example.order_service.infrastructure.persistence;

import com.example.order_service.domain.model.order.ReturnRequest;
import com.example.order_service.domain.model.order.ReturnRequest.ReturnStatus;
import com.example.order_service.domain.repository.ReturnRequestRepository;
import com.example.order_service.infrastructure.persistence.jpa.repository.ReturnRequestJpaRepository;
import com.example.order_service.infrastructure.persistence.mapper.ReturnRequestMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ReturnRequestRepositoryImpl implements ReturnRequestRepository {

    private final ReturnRequestJpaRepository jpaRepository;
    private final ReturnRequestMapper mapper;

    @Override
    public ReturnRequest save(ReturnRequest returnRequest) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(returnRequest)));
    }

    @Override
    public Optional<ReturnRequest> findById(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<ReturnRequest> findByOrderId(Long orderId) {
        return jpaRepository.findByOrderId(orderId).map(mapper::toDomain);
    }

    @Override
    public Page<ReturnRequest> findByUserId(Long userId, Pageable pageable) {
        return jpaRepository.findByUserId(userId, pageable).map(mapper::toDomain);
    }

    @Override
    public List<ReturnRequest> findByOrderIdAndStatus(Long orderId, ReturnStatus status) {
        return jpaRepository.findByOrderIdAndStatus(orderId, status).stream()
                .map(mapper::toDomain).toList();
    }
}
