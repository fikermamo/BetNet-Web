package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record ContactMessage(
        UUID id,
        UUID userId,
        String name,
        String email,
        String subject,
        String message,
        String status,
        String adminNote,
        UUID reviewedBy,
        Instant createdAt,
        Instant updatedAt
) {
}
