package com.realestate.service.engagement;

import com.realestate.domain.entity.ContactMessage;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.repository.engagement.ContactMessageRepository;
import com.realestate.security.AuthRateLimiter;
import com.realestate.service.administration.AuditService;
import com.realestate.service.auth.CredentialValidator;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ContactMessageService {

    private static final Set<String> ALLOWED_STATUSES = Set.of("NEW", "IN_REVIEW", "RESOLVED", "ARCHIVED");

    private final ContactMessageRepository contactMessageRepository;
    private final AuthRateLimiter rateLimiter;
    private final AuditService auditService;

    public ContactMessageService(ContactMessageRepository contactMessageRepository,
                                 AuthRateLimiter rateLimiter,
                                 AuditService auditService) {
        this.contactMessageRepository = contactMessageRepository;
        this.rateLimiter = rateLimiter;
        this.auditService = auditService;
    }

    public ContactMessage submit(UUID userId,
                                 String name,
                                 String email,
                                 String subject,
                                 String message,
                                 String rateLimitKey) {
        rateLimiter.checkAndRecord("contact", rateLimitKey, 5, Duration.ofMinutes(15));

        String validName = CredentialValidator.validateFullName(name, "name");
        String validEmail = CredentialValidator.normalizeEmail(email);
        if (validEmail == null) {
            throw AppException.badRequest("Please enter a valid email address.", "email");
        }
        String validSubject = subject == null ? "" : subject.trim();
        if (validSubject.length() < 3 || validSubject.length() > 140) {
            throw AppException.badRequest("Subject must be between 3 and 140 characters.", "subject");
        }
        String validMessage = message == null ? "" : message.trim();
        if (validMessage.length() < 10 || validMessage.length() > 2000) {
            throw AppException.badRequest("Message must be between 10 and 2000 characters.", "message");
        }

        Instant now = Instant.now();
        ContactMessage created = new ContactMessage(
                UUID.randomUUID(),
                userId,
                validName,
                validEmail,
                validSubject,
                validMessage,
                "NEW",
                null,
                null,
                now,
                now
        );
        contactMessageRepository.insert(created);
        return created;
    }

    public PagedResponse<ContactMessage> listForAdmin(String status, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        List<ContactMessage> items = contactMessageRepository.findAll(status, safePage, safeSize);
        long total = contactMessageRepository.countAll(status);
        int totalPages = (int) Math.ceil((double) total / safeSize);
        return new PagedResponse<>(items, safePage, safeSize, total, totalPages);
    }

    public ContactMessage updateStatus(UUID id, String status, String adminNote, UUID adminId) {
        ContactMessage existing = contactMessageRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Contact message not found."));
        String normalizedStatus = status == null ? "" : status.trim().toUpperCase();
        if (!ALLOWED_STATUSES.contains(normalizedStatus)) {
            throw AppException.badRequest("Invalid contact message status.", "status");
        }
        String cleanNote = adminNote == null ? existing.adminNote() : adminNote.trim();
        Instant now = Instant.now();
        contactMessageRepository.updateStatus(id, normalizedStatus, cleanNote, adminId, now);
        auditService.record(adminId, "CONTACT_MESSAGE_UPDATED", "CONTACT_MESSAGE", id,
                Map.of("status", normalizedStatus));
        return contactMessageRepository.findById(id).orElse(existing);
    }
}
