package com.realestate.domain.entity;

import com.realestate.domain.enums.DocumentType;

import java.time.Instant;
import java.util.UUID;

public record PropertyDocument(
        UUID id,
        UUID propertyId,
        DocumentType documentType,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        String privateFileKey,
        Instant submittedAt,
        Instant createdAt
) {
}
