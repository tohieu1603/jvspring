package com.example.order_service.application.dto;

import com.example.order_service.domain.model.order.ReturnRequest.ReturnStatus;
import com.example.order_service.domain.model.order.ReturnRequest.ReturnType;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReturnRequestDTO {
    private Long id;
    private Long orderId;
    private Long userId;
    private String reason;
    private ReturnType returnType;
    private ReturnStatus status;
    private BigDecimal refundAmount;
    private String adminNote;
    private List<String> images;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
