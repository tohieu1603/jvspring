package com.example.order_service.domain.model.order;

import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.model.order.valueobject.RefundAmount;
import com.example.order_service.domain.model.order.valueobject.ReturnReason;
import com.example.order_service.domain.model.order.valueobject.ReturnRequestId;
import com.example.order_service.domain.model.order.valueobject.UserId;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class ReturnRequest {

    public enum ReturnType {
        REFUND, EXCHANGE
    }

    public enum ReturnStatus {
        PENDING, APPROVED, REJECTED, COMPLETED
    }

    private ReturnRequestId id;
    private OrderId orderId;
    private UserId userId;
    private ReturnReason reason;
    private ReturnType returnType;
    private ReturnStatus status;
    private RefundAmount refundAmount;
    private String adminNote;
    /** JSON array of proof image URLs. */
    private String images;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private ReturnRequest() {}

    public static ReturnRequest create(OrderId orderId, UserId userId,
                                       ReturnReason reason, ReturnType returnType,
                                       RefundAmount refundAmount, String imagesJson) {
        ReturnRequest rr = new ReturnRequest();
        rr.orderId = orderId;
        rr.userId = userId;
        rr.reason = reason;
        rr.returnType = returnType;
        rr.status = ReturnStatus.PENDING;
        rr.refundAmount = refundAmount;
        rr.images = imagesJson;
        rr.createdAt = LocalDateTime.now();
        rr.updatedAt = LocalDateTime.now();
        return rr;
    }

    public static ReturnRequest reconstitute(ReturnRequestId id, OrderId orderId,
                                             UserId userId, ReturnReason reason,
                                             ReturnType returnType, ReturnStatus status,
                                             RefundAmount refundAmount, String adminNote,
                                             String imagesJson, LocalDateTime createdAt,
                                             LocalDateTime updatedAt) {
        ReturnRequest rr = new ReturnRequest();
        rr.id = id;
        rr.orderId = orderId;
        rr.userId = userId;
        rr.reason = reason;
        rr.returnType = returnType;
        rr.status = status;
        rr.refundAmount = refundAmount;
        rr.adminNote = adminNote;
        rr.images = imagesJson;
        rr.createdAt = createdAt;
        rr.updatedAt = updatedAt;
        return rr;
    }

    public void approve(String adminNote) {
        if (this.status != ReturnStatus.PENDING) {
            throw new IllegalStateException("Can only approve a PENDING return request");
        }
        this.status = ReturnStatus.APPROVED;
        this.adminNote = adminNote;
        this.updatedAt = LocalDateTime.now();
    }

    public void reject(String adminNote) {
        if (this.status != ReturnStatus.PENDING) {
            throw new IllegalStateException("Can only reject a PENDING return request");
        }
        this.status = ReturnStatus.REJECTED;
        this.adminNote = adminNote;
        this.updatedAt = LocalDateTime.now();
    }

    public void complete() {
        if (this.status != ReturnStatus.APPROVED) {
            throw new IllegalStateException("Can only complete an APPROVED return request");
        }
        this.status = ReturnStatus.COMPLETED;
        this.updatedAt = LocalDateTime.now();
    }

    // Convenience getters for infrastructure layer
    public Long getIdValue() {
        return id != null ? id.getValue() : null;
    }

    public Long getOrderIdValue() {
        return orderId != null ? orderId.getValue() : null;
    }

    public Long getUserIdValue() {
        return userId != null ? userId.getValue() : null;
    }
}
