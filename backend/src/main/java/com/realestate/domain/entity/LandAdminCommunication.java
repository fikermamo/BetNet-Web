package com.realestate.domain.entity;

import com.realestate.domain.enums.CommunicationChannel;
import com.realestate.domain.enums.CommunicationDirection;
import com.realestate.domain.enums.CommunicationStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record LandAdminCommunication(
        UUID id,
        UUID propertyVerificationId,
        UUID propertyId,
        UUID officeId,
        CommunicationChannel channel,
        CommunicationDirection direction,
        String threadId,
        String messageIdHeader,
        String inReplyToHeader,
        String subject,
        String body,
        String recipientEmail,
        String senderEmail,
        CommunicationStatus status,
        String failureReason,
        String officialName,
        String department,
        String referenceNumber,
        Instant contactedAt,
        UUID adminId,
        boolean adminConfirmed,
        List<AttachmentMeta> attachments,
        Instant createdAt,
        Instant updatedAt
) {
    public record AttachmentMeta(
            String storageKey,
            String originalFilename,
            String contentType,
            long fileSizeBytes,
            UUID sourcePropertyDocumentId
    ) {
    }
}
