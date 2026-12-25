package com.realestate.repository.user;

import com.realestate.domain.entity.PasswordResetToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository {

    void insert(PasswordResetToken token);

    Optional<PasswordResetToken> findValidByTokenHash(String tokenHash, Instant now);

    int markUsed(UUID id, Instant usedAt);

    int invalidateUnusedForUser(UUID userId, Instant usedAt);
}
