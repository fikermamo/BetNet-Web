package com.realestate.repository.user;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.RoleName;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    void insert(User user);

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(String normalizedEmail);

    Optional<User> findByPhone(String phone);

    Optional<User> findByLoginIdentifier(String identifier);

    boolean existsByEmail(String normalizedEmail);

    boolean existsByPhone(String phone);

    void deletePendingVerificationUser(UUID userId);

    int updateProfile(UUID id, String fullName, String email, String phone, Instant updatedAt);

    int updatePasswordHash(UUID id, String passwordHash, Instant updatedAt);

    int markEmailVerified(UUID id, Instant verifiedAt);

    int updateAccountStatus(UUID id, AccountStatus status, Instant updatedAt);

    List<User> findUsers(String search, RoleName role, AccountStatus status, int page, int size);

    long countUsers(String search, RoleName role, AccountStatus status);
}
