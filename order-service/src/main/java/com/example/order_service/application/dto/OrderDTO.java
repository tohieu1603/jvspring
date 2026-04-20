package com.example.order_service.application.dto;

import com.example.order_service.domain.model.order.OrderStatus;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderDTO {
    private Long id;
    private Long userId;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private String shippingAddress;
    private String notes;
    private List<OrderItemDTO> items;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private String failureReason;

    // Address snapshot
    private Long addressId;
    private String recipientName;
    private String recipientPhone;
    private String ward;
    private String district;
    private String city;
    private String country;
    private String postalCode;
}
