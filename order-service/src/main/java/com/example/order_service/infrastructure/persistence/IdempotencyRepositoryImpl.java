package com.example.order_service.infrastructure.persistence;

import com.example.order_service.domain.model.order.IdempotencyRecord;
import com.example.order_service.domain.repository.IdempotencyRepository;
import com.example.order_service.infrastructure.persistence.jpa.repository.IdempotencyJpaRepository;
import com.example.order_service.infrastructure.persistence.mapper.IdempotencyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class IdempotencyRepositoryImpl implements IdempotencyRepository {

    private final IdempotencyJpaRepository jpaRepository;
    private final IdempotencyMapper mapper;

    @Override
    public IdempotencyRecord save(IdempotencyRecord record) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(record)));
    }

    @Override
    public Optional<IdempotencyRecord> findById(String key) {
        return jpaRepository.findById(key).map(mapper::toDomain);
    }

    @Override
    public int deleteExpiredRecords(LocalDateTime now) {
        return jpaRepository.deleteExpiredRecords(now);
    }
}
