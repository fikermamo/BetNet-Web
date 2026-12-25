package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record PropertyImage(
        UUID id,
        UUID propertyId,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        String storageKey,
        int displayOrder,
        boolean primary,
        Instant createdAt
) {
}
