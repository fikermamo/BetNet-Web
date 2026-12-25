package com.realestate.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AgreementAcceptance(
        UUID id,
        UUID userId,
        String userRole,
        UUID agreementId,
        String agreementType,
        String agreementVersion,
        String contentSnapshot,
        BigDecimal commissionRate,
        UUID propertyId,
        UUID transactionId,
        String status,
        Instant acceptedAt
) {
}
