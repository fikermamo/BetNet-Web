package com.realestate.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SaleTransaction(
        UUID id,
        UUID purchaseRequestId,
        UUID propertyId,
        String propertyTitle,
        UUID buyerId,
        String buyerName,
        UUID sellerId,
        String sellerName,
        BigDecimal salePrice,
        BigDecimal commissionRate,
        BigDecimal commissionAmount,
        BigDecimal estimatedSellerProceeds,
        BigDecimal settledAmount,
        String paymentStatus,
        String settlementStatus,
        boolean transferConditionsMet,
        String status,
        String paymentMode,
        String providerName,
        String providerReference,
        Instant createdAt,
        Instant updatedAt
) {
}
