package com.example.order_service.infrastructure.persistence.mapper;

import com.example.order_service.domain.model.order.ReturnRequest;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.model.order.valueobject.RefundAmount;
import com.example.order_service.domain.model.order.valueobject.ReturnReason;
import com.example.order_service.domain.model.order.valueobject.ReturnRequestId;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.infrastructure.persistence.jpa.entity.ReturnRequestJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class ReturnRequestMapper {

    public ReturnRequest toDomain(ReturnRequestJpaEntity e) {
        if (e == null) return null;

        ReturnRequestId id = e.getId() != null ? ReturnRequestId.of(e.getId()) : null;
        RefundAmount refundAmount = e.getRefundAmount() != null
                ? RefundAmount.of(e.getRefundAmount()) : null;
        ReturnReason reason = (e.getReason() != null && !e.getReason().isBlank())
                ? ReturnReason.of(e.getReason()) : null;

        return ReturnRequest.reconstitute(
                id,
                OrderId.of(e.getOrderId()),
                UserId.of(e.getUserId()),
                reason,
                e.getReturnType(),
                e.getStatus(),
                refundAmount,
                e.getAdminNote(),
                e.getImages(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    public ReturnRequestJpaEntity toEntity(ReturnRequest d) {
        if (d == null) return null;
        return ReturnRequestJpaEntity.builder()
                .id(d.getIdValue())
                .orderId(d.getOrderIdValue())
                .userId(d.getUserIdValue())
                .reason(d.getReason() != null ? d.getReason().getValue() : null)
                .returnType(d.getReturnType())
                .status(d.getStatus())
                .refundAmount(d.getRefundAmount() != null ? d.getRefundAmount().getValue() : null)
                .adminNote(d.getAdminNote())
                .images(d.getImages())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .build();
    }
}
