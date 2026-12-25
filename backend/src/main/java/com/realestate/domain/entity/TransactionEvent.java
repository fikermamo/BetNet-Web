package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record TransactionEvent(
        UUID id,
        UUID transactionId,
        String eventType,
        UUID actorUserId,
        String actorRole,
        String details,
        boolean demoMode,
        Instant createdAt
) {
}
