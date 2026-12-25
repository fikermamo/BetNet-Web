package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record EmailVerificationToken(
        UUID id,
        UUID userId,
        String tokenHash,
        Instant expiresAt,
        Instant usedAt,
        Instant createdAt,
        int attemptCount,
        int maxAttempts
) {
}
