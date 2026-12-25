package com.realestate.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CommissionPayment(
        UUID id,
        UUID transactionId,
        UUID userId,
        String partyRole,
        BigDecimal amountDue,
        String paymentMethod,
        String referenceNumber,
        String receiptStorageKey,
        String receiptFilename,
        String status,
        String adminNote,
        UUID verifiedByAdminId,
        Instant submittedAt,
        Instant reviewedAt
) {
}
