package com.example.analytics_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventDTO {

    private Long id;
    private String eventType;
    private Long userId;
    private String referenceId;
    private String referenceType;
    private String metadata;
    private String ipAddress;
    private Instant createdAt;
}
