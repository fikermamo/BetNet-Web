package com.realestate.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CommissionAgreement(
        UUID id,
        String agreementType,
        String version,
        String title,
        String summary,
        String content,
        BigDecimal commissionRate,
        String status,
        Instant effectiveDate,
        UUID createdByAdminId,
        Instant createdAt,
        Instant publishedAt
) {
}
