package com.realestate.domain.entity;

import com.realestate.domain.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record Notification(
        UUID id,
        UUID userId,
        NotificationType notificationType,
        String title,
        String message,
        String payloadJson,
        boolean read,
        Instant createdAt,
        Instant readAt
) {
}
