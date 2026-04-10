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

    /** After this many minutes a PROCESSING record is considered stalled and can be retried. */
    private static final int PROCESSING_TIMEOUT_MINUTES = 5;

    private final IdempotencyRepository idempotencyRepository;

    @Value("${order.idempotency-key-ttl-minutes:30}")
    private int ttlMinutes;

    /**
     * Finds a non-expired idempotency record by key.
     *
     * <p>If the record exists with status "PROCESSING" and was started more than
     * {@value #PROCESSING_TIMEOUT_MINUTES} minutes ago, it is considered stalled:
     * its status is reset to "FAILED" and an empty Optional is returned so the caller
     * can retry the operation.
     */
    @Transactional
    public Optional<IdempotencyRecord> findByKey(String key) {
        return idempotencyRepository.findById(key)
                .filter(record -> !record.isExpired())
                .map(record -> {
                    // Detect stalled PROCESSING records and allow retry
                    if ("PROCESSING".equals(record.getStatus())
                            && record.getProcessingStartedAt() != null
                            && record.getProcessingStartedAt()
                                    .isBefore(LocalDateTime.now().minusMinutes(PROCESSING_TIMEOUT_MINUTES))) {

                        log.warn("Idempotency record {} has been PROCESSING for more than {} minutes; "
                                + "marking as FAILED to allow retry", key, PROCESSING_TIMEOUT_MINUTES);
                        record.setStatus("FAILED");
                        record.setResponseBody("Timed out after " + PROCESSING_TIMEOUT_MINUTES + " minutes");
                        idempotencyRepository.save(record);
                        // Return empty so the caller treats this as a missing record and retries
                        return null;
                    }
                    return record;
                })
                // filter(null) removes the null placeholder added above
                .filter(java.util.Objects::nonNull);
    }

    @Transactional
    public IdempotencyRecord createRecord(String key, Long orderId, String status) {
        IdempotencyRecord record = IdempotencyRecord.builder()
                .idempotencyKey(key)
                .orderId(orderId)
                .status(status)
                .expiresAt(LocalDateTime.now().plusMinutes(ttlMinutes))
                // Track when PROCESSING began so we can detect timeouts
                .processingStartedAt("PROCESSING".equals(status) ? LocalDateTime.now() : null)
                .build();

        return idempotencyRepository.save(record);
    }

    @Transactional
    public void updateRecord(String key, Long orderId, String status, String responseBody) {
        idempotencyRepository.findById(key).ifPresent(record -> {
            record.setOrderId(orderId);
            record.setStatus(status);
            record.setResponseBody(responseBody);
            // Reset processingStartedAt when the record leaves PROCESSING
            if (!"PROCESSING".equals(status)) {
                record.setProcessingStartedAt(null);
            }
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
