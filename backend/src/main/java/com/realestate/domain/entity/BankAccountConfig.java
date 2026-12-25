package com.realestate.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record BankAccountConfig(
        UUID id,
        String bankName,
        String accountHolderName,
        String accountNumber,
        String telebirrNumber,
        String instructions,
        boolean active,
        UUID updatedBy,
        Instant createdAt,
        Instant updatedAt
) {
}
