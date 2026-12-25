package com.realestate.domain.entity;

import com.realestate.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Payment(
        UUID id,
        UUID sellerId,
        UUID subscriptionId,
        BigDecimal amount,
        String currency,
        String paymentProvider,
        String transactionReference,
        String providerTransactionId,
        PaymentStatus paymentStatus,
        String payerName,
        BigDecimal submittedAmount,
        Instant paymentDate,
        String bankTransactionId,
        String receiptStorageKey,
        String receiptFileName,
        String receiptContentType,
        Long receiptSizeBytes,
        Instant submittedAt,
        UUID verifiedBy,
        Instant verifiedAt,
        String rejectionReason,
        Instant paidAt,
        Instant createdAt,
        Instant updatedAt
) {
}
