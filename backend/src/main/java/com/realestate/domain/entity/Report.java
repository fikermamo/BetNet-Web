package com.realestate.domain.entity;

import com.realestate.domain.enums.ReportStatus;

import java.time.Instant;
import java.util.UUID;

public record Report(
        UUID id,
        UUID reporterId,
        UUID propertyId,
        UUID reportedUserId,
        String reason,
        String description,
        ReportStatus reportStatus,
        String resolution,
        UUID reviewerId,
        Instant createdAt,
        Instant updatedAt
) {
}
