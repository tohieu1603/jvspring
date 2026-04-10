package com.example.notification_service.dto;

import java.time.Instant;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationDTO {
    private Long id;
    private Long userId;
    private String type;
    private String channel;
    private String title;
    private String content;
    private String status;
    private boolean isRead;
    private String errorMessage;
    private String referenceType;
    private String referenceId;
    private Instant createdAt;
    private Instant sentAt;
    private Instant readAt;
}
