package com.example.order_service.domain.repository;

import com.example.order_service.domain.model.order.IdempotencyRecord;

import java.time.LocalDateTime;
import java.util.Optional;

public interface IdempotencyRepository {

    IdempotencyRecord save(IdempotencyRecord record);

    Optional<IdempotencyRecord> findById(String key);

    int deleteExpiredRecords(LocalDateTime now);
}
