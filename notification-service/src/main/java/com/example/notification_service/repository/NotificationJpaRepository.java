package com.example.notification_service.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.notification_service.entity.NotificationJpaEntity;

@Repository
public interface NotificationJpaRepository extends JpaRepository<NotificationJpaEntity, Long> {

    Page<NotificationJpaEntity> findByUserId(Long userId, Pageable pageable);

    Page<NotificationJpaEntity> findByUserIdAndIsRead(Long userId, boolean isRead, Pageable pageable);

    long countByUserIdAndIsRead(Long userId, boolean isRead);

    Page<NotificationJpaEntity> findByUserIdAndType(Long userId, String type, Pageable pageable);

    @Modifying
    @Query("UPDATE NotificationJpaEntity n SET n.isRead = true, n.readAt = :readAt, n.status = :status WHERE n.userId = :userId AND n.isRead = false")
    int markAllAsReadByUserId(@Param("userId") Long userId,
                              @Param("readAt") java.time.Instant readAt,
                              @Param("status") String status);

    /**
     * Cursor pagination theo user — lấy notification có id &lt; cursor (feed mới nhất trước).
     * Dùng cho infinite scroll trên mobile app.
     */
    @Query("SELECT n FROM NotificationJpaEntity n WHERE n.userId = :userId AND n.id < :cursor ORDER BY n.id DESC")
    List<NotificationJpaEntity> findByUserIdAfterCursor(
            @Param("userId") Long userId,
            @Param("cursor") Long cursor,
            Pageable limit);
}
