package com.example.inventory_service.application.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationResult {
    private String orderId;
    private boolean success;
    private String message;

    public static ReservationResult success(String orderId) {
        return ReservationResult.builder()
            .orderId(orderId)
            .success(true)
            .message("Stock reserved successfully")
            .build();
    }

    public static ReservationResult failure(String orderId, String message) {
        return ReservationResult.builder()
            .orderId(orderId)
            .success(false)
            .message(message)
            .build();
    }
}
