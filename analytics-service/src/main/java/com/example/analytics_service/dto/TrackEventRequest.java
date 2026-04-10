package com.example.analytics_service.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrackEventRequest {

    @NotBlank(message = "eventType is required")
    private String eventType;

    private Long userId;

    private String referenceId;

    private String referenceType;

    private String metadata;

    private String ipAddress;
}
