package com.realestate.domain.entity;

import com.realestate.domain.enums.VerificationStatus;

import java.time.Instant;
import java.util.UUID;

public record SellerVerificationHistory(
        UUID id,
        UUID sellerId,
        VerificationStatus previousStatus,
        VerificationStatus newStatus,
        UUID actorId,
        String notes,
        Instant createdAt
) {
}
