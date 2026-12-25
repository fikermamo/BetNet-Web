package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record TransactionDocument(
        UUID id,
        UUID transactionId,
        UUID uploadedByUserId,
        String documentType,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        String privateFileKey,
        Instant uploadedAt
) {
}
