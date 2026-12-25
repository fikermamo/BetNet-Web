package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record Message(
        UUID id,
        UUID conversationId,
        UUID senderId,
        String messageContent,
        Instant sentAt,
        Instant readAt
) {
}
