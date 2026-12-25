package com.realestate.domain.entity;

import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;

import java.time.Instant;
import java.util.UUID;

public record SellerProfile(
        UUID id,
        UUID userId,
        SellerType sellerType,
        String displayName,
        String bio,
        String businessRegistrationNumber,
        String licenseNumber,
        VerificationStatus verificationStatus,
        String reviewNotes,
        UUID reviewedBy,
        Instant reviewedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
