package com.example.order_service.infrastructure.persistence.mapper;

import com.example.order_service.domain.model.order.IdempotencyRecord;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.infrastructure.persistence.jpa.entity.IdempotencyJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class IdempotencyMapper {

    public IdempotencyRecord toDomain(IdempotencyJpaEntity e) {
        if (e == null) return null;
        OrderId orderId = e.getOrderId() != null ? OrderId.of(e.getOrderId()) : null;
        return IdempotencyRecord.reconstitute(
                IdempotencyKey.of(e.getIdempotencyKey()),
                orderId,
                e.getStatus(),
                e.getResponseBody(),
                e.getCreatedAt(),
                e.getExpiresAt(),
                e.getProcessingStartedAt()
        );
    }

    public IdempotencyJpaEntity toEntity(IdempotencyRecord d) {
        if (d == null) return null;
        return IdempotencyJpaEntity.builder()
                .idempotencyKey(d.getIdempotencyKeyValue())
                .orderId(d.getOrderIdValue())
                .status(d.getStatus())
                .responseBody(d.getResponseBody())
                .createdAt(d.getCreatedAt())
                .expiresAt(d.getExpiresAt())
                .processingStartedAt(d.getProcessingStartedAt())
                .build();
    }
}
