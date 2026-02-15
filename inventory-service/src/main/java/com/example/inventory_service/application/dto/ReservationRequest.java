package com.example.inventory_service.application.dto;

import java.util.Map;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationRequest {
    private String orderId;
    private Map<Long, Integer> items; // productId -> quantity
}
