package com.realestate.repository.engagement;

import com.realestate.domain.entity.ContactMessage;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContactMessageRepository {

    void insert(ContactMessage message);

    Optional<ContactMessage> findById(UUID id);

    List<ContactMessage> findAll(String status, int page, int size);

    long countAll(String status);

    void updateStatus(UUID id, String status, String adminNote, UUID reviewedBy, Instant updatedAt);
}
