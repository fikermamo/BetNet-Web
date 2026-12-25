package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record LandAdminOffice(
        UUID id,
        String officeName,
        String region,
        String city,
        String subCity,
        String department,
        String officialEmail,
        boolean emailVerified,
        boolean acceptsEmail,
        String phone,
        String physicalAddress,
        String notes,
        boolean active,
        UUID verifiedBy,
        Instant verifiedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
