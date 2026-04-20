package com.example.order_service.application.service;

import com.example.order_service.domain.model.order.IdempotencyRecord;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.repository.IdempotencyRepository;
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

    private static final int PROCESSING_TIMEOUT_MINUTES = 5;

    private final IdempotencyRepository idempotencyRepository;

    @Value("${order.idempotency-key-ttl-minutes:30}")
    private int ttlMinutes;

    @Transactional
    public Optional<IdempotencyRecord> findByKey(String key) {
        return idempotencyRepository.findById(key)
                .filter(record -> !record.isExpired())
                .map(record -> {
                    if ("PROCESSING".equals(record.getStatus())
                            && record.getProcessingStartedAt() != null
                            && record.getProcessingStartedAt()
                                    .isBefore(LocalDateTime.now().minusMinutes(PROCESSING_TIMEOUT_MINUTES))) {

                        log.warn("Idempotency record {} has been PROCESSING for more than {} minutes; "
                                + "marking as FAILED to allow retry", key, PROCESSING_TIMEOUT_MINUTES);
                        record.markFailed("Timed out after " + PROCESSING_TIMEOUT_MINUTES + " minutes");
                        idempotencyRepository.save(record);
                        return null;
                    }
                    return record;
                })
                .filter(java.util.Objects::nonNull);
    }

    @Transactional
    public IdempotencyRecord createRecord(String key, Long orderId, String status) {
        OrderId orderIdVo = orderId != null ? OrderId.of(orderId) : null;
        IdempotencyRecord record = IdempotencyRecord.create(
                IdempotencyKey.of(key),
                orderIdVo,
                status,
                LocalDateTime.now().plusMinutes(ttlMinutes)
        );
        return idempotencyRepository.save(record);
    }

    @Transactional
    public void updateRecord(String key, Long orderId, String status, String responseBody) {
        idempotencyRepository.findById(key).ifPresent(record -> {
            OrderId orderIdVo = orderId != null ? OrderId.of(orderId) : null;
            record.updateStatus(orderIdVo, status, responseBody);
            idempotencyRepository.save(record);
        });
    }

    @Scheduled(fixedRate = 300000)
    @Transactional
    public void cleanupExpiredRecords() {
        int deleted = idempotencyRepository.deleteExpiredRecords(LocalDateTime.now());
        if (deleted > 0) {
            log.info("Cleaned up {} expired idempotency records", deleted);
        }
    }
}
