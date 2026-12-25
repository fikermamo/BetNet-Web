package com.realestate.service.engagement;

import com.realestate.domain.entity.Notification;
import com.realestate.domain.enums.NotificationType;
import com.realestate.presentation.dto.EngagementDtos.AdminNotificationView;
import com.realestate.presentation.dto.EngagementDtos.NotificationView;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.repository.engagement.NotificationRepository;
import com.realestate.repository.engagement.NotificationRepository.AdminNotificationRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;

    public NotificationService(NotificationRepository notificationRepository, ObjectMapper objectMapper) {
        this.notificationRepository = notificationRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Records an in-app notification safely so downstream notification storage issues never fail primary transactions.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifySafely(UUID userId,
                             NotificationType type,
                             String title,
                             String message,
                             Map<String, Object> payload) {
        try {
            String payloadJson = objectMapper.writeValueAsString(payload == null ? Map.of() : payload);
            notificationRepository.insert(new Notification(
                    UUID.randomUUID(),
                    userId,
                    type,
                    title,
                    message,
                    payloadJson,
                    false,
                    Instant.now(),
                    null
            ));
        } catch (RuntimeException ex) {
            log.warn("Non-fatal notification write failure for user {} type {}: {}", userId, type, ex.getMessage());
        }
    }

    public PagedResponse<NotificationView> listMine(UUID userId, boolean unreadOnly, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        List<NotificationView> items = notificationRepository.findForUser(userId, unreadOnly, safePage, safeSize)
                .stream()
                .map(this::toView)
                .toList();
        long total = notificationRepository.countForUser(userId, unreadOnly);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public long countUnread(UUID userId) {
        return notificationRepository.countForUser(userId, true);
    }

    @Transactional
    public void markRead(UUID userId, UUID notificationId) {
        notificationRepository.markRead(notificationId, userId, Instant.now());
    }

    @Transactional
    public void markAllRead(UUID userId) {
        notificationRepository.markAllRead(userId, Instant.now());
    }

    public PagedResponse<AdminNotificationView> listAllForAdmin(NotificationType type, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<AdminNotificationView> items = notificationRepository.findAllForAdmin(type, safePage, safeSize)
                .stream()
                .map(this::toAdminView)
                .toList();
        long total = notificationRepository.countAllForAdmin(type);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    private NotificationView toView(Notification n) {
        return new NotificationView(
                n.id(),
                n.userId(),
                n.notificationType(),
                n.title(),
                n.message(),
                n.read(),
                n.createdAt(),
                n.readAt()
        );
    }

    private AdminNotificationView toAdminView(AdminNotificationRow row) {
        Notification n = row.notification();
        return new AdminNotificationView(
                n.id(),
                n.userId(),
                row.recipientName(),
                row.recipientEmail(),
                n.notificationType(),
                n.title(),
                n.message(),
                n.read(),
                n.createdAt()
        );
    }
}
