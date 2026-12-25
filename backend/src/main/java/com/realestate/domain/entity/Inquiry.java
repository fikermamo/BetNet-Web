package com.realestate.domain.entity;

import com.realestate.domain.enums.InquiryStatus;

import java.time.Instant;
import java.util.UUID;

public record Inquiry(
        UUID id,
        UUID buyerId,
        UUID sellerId,
        UUID propertyId,
        String subject,
        InquiryStatus inquiryStatus,
        Instant createdAt,
        Instant updatedAt
) {
}
