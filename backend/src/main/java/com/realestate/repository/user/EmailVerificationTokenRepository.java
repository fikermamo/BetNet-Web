package com.realestate.repository.user;

import com.realestate.domain.entity.EmailVerificationToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationTokenRepository {

    void insert(EmailVerificationToken token);

    Optional<EmailVerificationToken> findValidByTokenHash(String tokenHash, Instant now);

    int markUsed(UUID id, Instant usedAt);

    int invalidateUnusedForUser(UUID userId, Instant usedAt);
}
