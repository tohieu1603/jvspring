package com.example.notification_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.example.notification_service.dto.NotificationDTO;
import com.example.notification_service.dto.SendNotificationRequest;
import com.example.notification_service.service.NotificationApplicationService;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.CursorPage;
import com.microservices.common.security.AuthenticatedUser;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Notification management API")
public class NotificationController {

    private final NotificationApplicationService notificationService;

    @PostMapping("/send")
    @Operation(summary = "Send a notification (ADMIN/SYSTEM role required)")
    public ResponseEntity<ApiResponse<NotificationDTO>> send(
            @Valid @RequestBody SendNotificationRequest request) {
        NotificationDTO dto = notificationService.send(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Notification sent", dto));
    }

    @GetMapping("/my")
    @Operation(summary = "Get my notifications (offset paginated)")
    public ResponseEntity<ApiResponse<Page<NotificationDTO>>> getMyNotifications(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.getMyNotifications(user.getUserId(), page, size)));
    }

    /**
     * Cursor-based feed (infinite scroll) — tối ưu cho mobile.
     * Lần đầu gọi: không truyền cursor → lấy notification mới nhất.
     * Lần sau: truyền nextCursor từ response trước.
     */
    @GetMapping("/my/feed")
    @Operation(summary = "Get my notifications feed (cursor pagination, newest first)")
    public ResponseEntity<ApiResponse<CursorPage<NotificationDTO>>> getMyFeed(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                notificationService.getMyNotificationsByCursor(user.getUserId(), cursor, size)));
    }

    @GetMapping("/my/unread-count")
    @Operation(summary = "Get unread notification count for current user")
    public ResponseEntity<ApiResponse<Long>> getUnreadCount(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.getUnreadCount(user.getUserId())));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a specific notification by ID")
    public ResponseEntity<ApiResponse<NotificationDTO>> getNotification(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.getNotification(id, user.getUserId())));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<ApiResponse<NotificationDTO>> markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.markAsRead(user.getUserId(), id)));
    }

    @PutMapping("/my/read-all")
    @Operation(summary = "Mark all notifications as read for current user")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(
            @AuthenticationPrincipal AuthenticatedUser user) {
        notificationService.markAllAsRead(user.getUserId());
        return ResponseEntity.ok(ApiResponse.success("All notifications marked as read", null));
    }
}
