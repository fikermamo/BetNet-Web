package com.realestate.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PurchaseRequest(
        UUID id,
        UUID propertyId,
        String propertyTitle,
        UUID buyerId,
        String buyerName,
        UUID sellerId,
        String sellerName,
        BigDecimal offeredPrice,
        String conditions,
        String status,
        String sellerNote,
        Instant createdAt,
        Instant updatedAt
) {
}
