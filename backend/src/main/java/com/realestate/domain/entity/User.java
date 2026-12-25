package com.realestate.domain.entity;

import com.realestate.domain.enums.AccountStatus;

import java.time.Instant;
import java.util.UUID;

public record User(
        UUID id,
        String fullName,
        String email,
        String phone,
        String passwordHash,
        AccountStatus accountStatus,
        Instant emailVerifiedAt,
        Instant phoneVerifiedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
