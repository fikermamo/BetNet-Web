package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record Conversation(
        UUID id,
        UUID inquiryId,
        Instant createdAt
) {
}
