package com.example.notification_service.dto;

import com.example.notification_service.entity.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendNotificationRequest {

    @NotNull
    private Long userId;

    @NotNull
    private NotificationType type;

    // Required for EMAIL/SMS; nullable for IN_APP/PUSH
    private String channel;

    @NotBlank
    private String title;

    @NotBlank
    private String content;

    private String referenceType;

    private String referenceId;
}
