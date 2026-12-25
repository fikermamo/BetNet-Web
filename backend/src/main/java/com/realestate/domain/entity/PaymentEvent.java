package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record PaymentEvent(
        UUID id,
        UUID paymentId,
        String providerEventId,
        String eventType,
        String eventPayloadJson,
        Instant processedAt,
        Instant createdAt
) {
}
