package com.realestate.domain.entity;

import com.realestate.domain.enums.BillingInterval;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SubscriptionPlan(
        UUID id,
        String name,
        String description,
        BigDecimal price,
        String currency,
        BillingInterval billingInterval,
        int maxActiveListings,
        String featuresJson,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
