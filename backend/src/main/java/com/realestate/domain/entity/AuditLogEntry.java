package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record AuditLogEntry(
        UUID id,
        UUID actorId,
        String action,
        String entityType,
        UUID entityId,
        String metadataJson,
        Instant createdAt
) {
}
