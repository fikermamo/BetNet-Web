package com.realestate.domain.entity;

import com.realestate.domain.enums.InspectionResult;

import java.time.Instant;
import java.util.UUID;

public record PropertyInspection(
        UUID id,
        UUID propertyId,
        UUID inspectorId,
        Instant scheduledAt,
        Instant inspectionDate,
        InspectionResult inspectionResult,
        String findings,
        String evidenceFileKeysJson,
        Instant createdAt,
        Instant updatedAt
) {
}
