package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record TransactionDispute(
        UUID id,
        UUID transactionId,
        UUID reportedByUserId,
        String reason,
        String description,
        String status,
        String adminResponse,
        UUID reviewedByAdminId,
        Instant createdAt,
        Instant updatedAt
) {
}
