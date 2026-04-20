package com.example.notification_service.service;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.notification_service.dto.NotificationDTO;
import com.example.notification_service.dto.SendNotificationRequest;
import com.example.notification_service.entity.NotificationJpaEntity;
import com.example.notification_service.entity.NotificationStatus;
import com.example.notification_service.entity.NotificationType;
import com.example.notification_service.repository.NotificationJpaRepository;
import com.example.notification_service.exception.NotificationNotFoundException;
import com.example.notification_service.email.EmailService;
import com.microservices.common.dto.CursorPage;

import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationApplicationService {

    private final NotificationJpaRepository repository;
    private final EmailService emailService;

    @Transactional
    public NotificationDTO send(SendNotificationRequest req) {
        NotificationJpaEntity entity = NotificationJpaEntity.builder()
                .userId(req.getUserId())
                .type(req.getType().name())
                .channel(req.getChannel())
                .title(req.getTitle())
                .content(req.getContent())
                .status(NotificationStatus.PENDING.name())
                .referenceType(req.getReferenceType())
                .referenceId(req.getReferenceId())
                .build();

        if (req.getType() == NotificationType.EMAIL) {
            // Persist the record on the transaction thread, dispatch email concurrently on ForkJoin,
            // then join before writing the final status — keeping all DB writes inside the transaction.
            entity = repository.save(entity);

            final String channel = req.getChannel();
            final String title   = req.getTitle();
            final String content = req.getContent();
            CompletableFuture<Void> emailFuture = CompletableFuture.runAsync(
                    () -> emailService.send(channel, title, content));

            try {
                emailFuture.join(); // wait for SMTP; DB writes below stay on transaction thread
                entity.setStatus(NotificationStatus.SENT.name());
                entity.setSentAt(Instant.now());
            } catch (Exception e) {
                log.error("Failed to send EMAIL notification id={}: {}", entity.getId(), e.getMessage());
                entity.setStatus(NotificationStatus.FAILED.name());
                entity.setErrorMessage(e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
            }
        } else if (req.getType() == NotificationType.IN_APP) {
            // Just persisted — no external dispatch needed
            entity = repository.save(entity);
            entity.setStatus(NotificationStatus.SENT.name());
            entity.setSentAt(Instant.now());
        } else {
            // SMS / PUSH — not implemented, mock as SENT
            log.info("{} notification not implemented yet, marking SENT for userId={}", req.getType(), req.getUserId());
            entity = repository.save(entity);
            entity.setStatus(NotificationStatus.SENT.name());
            entity.setSentAt(Instant.now());
        }

        entity = repository.save(entity);
        return toDTO(entity);
    }

    @Transactional(readOnly = true)
    public Page<NotificationDTO> getMyNotifications(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return repository.findByUserId(userId, pageable).map(this::toDTO);
    }

    /**
     * Cursor-based pagination — infinite scroll feed (newest first).
     * Lần đầu gọi: truyền cursor = null hoặc Long.MAX_VALUE → lấy notification mới nhất.
     * Lần sau: truyền nextCursor từ response trước.
     */
    @Transactional(readOnly = true)
    public CursorPage<NotificationDTO> getMyNotificationsByCursor(Long userId, Long cursor, int size) {
        int clampedSize = Math.max(1, Math.min(size, 100));
        long safeCursor = cursor != null ? cursor : Long.MAX_VALUE;

        List<NotificationJpaEntity> fetched = repository.findByUserIdAfterCursor(
                userId, safeCursor, PageRequest.ofSize(clampedSize + 1));

        boolean hasNext = fetched.size() > clampedSize;
        List<NotificationJpaEntity> pageItems = hasNext ? fetched.subList(0, clampedSize) : fetched;

        List<NotificationDTO> items = pageItems.stream().map(this::toDTO).toList();
        Long nextCursor = hasNext ? pageItems.get(pageItems.size() - 1).getId() : null;

        return CursorPage.<NotificationDTO>builder()
                .items(items)
                .nextCursor(nextCursor)
                .hasNext(hasNext)
                .size(items.size())
                .build();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return repository.countByUserIdAndIsRead(userId, false);
    }

    @Transactional
    public NotificationDTO markAsRead(Long userId, Long notificationId) {
        NotificationJpaEntity entity = repository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found: " + notificationId));

        if (!entity.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Notification does not belong to the requesting user");
        }

        entity.setRead(true);
        entity.setReadAt(Instant.now());
        entity.setStatus(NotificationStatus.READ.name());
        return toDTO(repository.save(entity));
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        repository.markAllAsReadByUserId(userId, Instant.now(), NotificationStatus.READ.name());
    }

    @Transactional(readOnly = true)
    public NotificationDTO getNotification(Long id, Long userId) {
        NotificationJpaEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found: " + id));

        if (!entity.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Notification does not belong to the requesting user");
        }

        return toDTO(entity);
    }

    private NotificationDTO toDTO(NotificationJpaEntity e) {
        return NotificationDTO.builder()
                .id(e.getId())
                .userId(e.getUserId())
                .type(e.getType())
                .channel(e.getChannel())
                .title(e.getTitle())
                .content(e.getContent())
                .status(e.getStatus())
                .isRead(e.isRead())
                .errorMessage(e.getErrorMessage())
                .referenceType(e.getReferenceType())
                .referenceId(e.getReferenceId())
                .createdAt(e.getCreatedAt())
                .sentAt(e.getSentAt())
                .readAt(e.getReadAt())
                .build();
    }
}
