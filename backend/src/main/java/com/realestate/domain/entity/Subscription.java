package com.realestate.domain.entity;

import com.realestate.domain.enums.SubscriptionStatus;

import java.time.Instant;
import java.util.UUID;

public record Subscription(
        UUID id,
        UUID sellerId,
        UUID planId,
        SubscriptionStatus subscriptionStatus,
        Instant startDate,
        Instant endDate,
        Instant gracePeriodEnd,
        boolean autoRenew,
        Instant createdAt,
        Instant updatedAt
) {
}
