package com.realestate.repository.engagement;

import com.realestate.domain.entity.Notification;
import com.realestate.domain.enums.NotificationType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificationRepository {

    record AdminNotificationRow(
            Notification notification,
            String recipientName,
            String recipientEmail
    ) {
    }

    void insert(Notification notification);

    List<Notification> findForUser(UUID userId, boolean unreadOnly, int page, int size);

    long countForUser(UUID userId, boolean unreadOnly);

    int markRead(UUID notificationId, UUID userId, Instant readAt);

    int markAllRead(UUID userId, Instant readAt);

    List<AdminNotificationRow> findAllForAdmin(NotificationType type, int page, int size);

    long countAllForAdmin(NotificationType type);
}
