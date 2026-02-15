package com.example.order_service.application.service;

import com.example.order_service.domain.IdempotencyRecord;
import com.example.order_service.infrastructure.persistence.IdempotencyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class IdempotencyService {

    private final IdempotencyRepository idempotencyRepository;

    @Value("${order.idempotency-key-ttl-minutes:30}")
    private int ttlMinutes;

    @Transactional(readOnly = true)
    public Optional<IdempotencyRecord> findByKey(String key) {
        return idempotencyRepository.findById(key)
                .filter(record -> !record.isExpired());
    }

    @Transactional
    public IdempotencyRecord createRecord(String key, Long orderId, String status) {
        IdempotencyRecord record = IdempotencyRecord.builder()
                .idempotencyKey(key)
                .orderId(orderId)
                .status(status)
                .expiresAt(LocalDateTime.now().plusMinutes(ttlMinutes))
                .build();

        return idempotencyRepository.save(record);
    }

    @Transactional
    public void updateRecord(String key, Long orderId, String status, String responseBody) {
        idempotencyRepository.findById(key).ifPresent(record -> {
            record.setOrderId(orderId);
            record.setStatus(status);
            record.setResponseBody(responseBody);
            idempotencyRepository.save(record);
        });
    }

    @Scheduled(fixedRate = 300000) // Every 5 minutes
    @Transactional
    public void cleanupExpiredRecords() {
        int deleted = idempotencyRepository.deleteExpiredRecords(LocalDateTime.now());
        if (deleted > 0) {
            log.info("Cleaned up {} expired idempotency records", deleted);
        }
    }
}
