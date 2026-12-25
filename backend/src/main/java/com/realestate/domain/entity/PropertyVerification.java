package com.realestate.domain.entity;

import com.realestate.domain.enums.VerificationStatus;

import java.time.Instant;
import java.util.UUID;

public record PropertyVerification(
        UUID id,
        UUID propertyId,
        VerificationStatus verificationStatus,
        UUID reviewerId,
        String reviewNotes,
        boolean inspectionRequired,
        Instant approvedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
