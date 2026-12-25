package com.realestate.domain.entity;

import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.VerificationStatus;

import java.time.Instant;
import java.util.UUID;

public record SellerVerificationDocument(
        UUID id,
        UUID sellerId,
        DocumentType documentType,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        String privateFileKey,
        VerificationStatus reviewStatus,
        UUID reviewerId,
        String rejectionReason,
        Instant submittedAt,
        Instant reviewedAt,
        Instant createdAt
) {
}
