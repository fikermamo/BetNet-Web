package com.realestate.presentation.dto;

import com.realestate.domain.enums.CommunicationChannel;
import com.realestate.domain.enums.CommunicationDirection;
import com.realestate.domain.enums.CommunicationStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class LandAdminDtos {

    private LandAdminDtos() {
    }

    public record LandAdminOfficeRequest(
            @NotBlank(message = "Office name is required")
            @Size(max = 200)
            String officeName,
            @NotBlank(message = "Region is required")
            @Size(max = 100)
            String region,
            @NotBlank(message = "City is required")
            @Size(max = 100)
            String city,
            @Size(max = 100)
            String subCity,
            @Size(max = 150)
            String department,
            @Email(message = "Enter a valid official email address")
            @Size(max = 150)
            String officialEmail,
            boolean emailVerified,
            boolean acceptsEmail,
            @Size(max = 50)
            String phone,
            @Size(max = 255)
            String physicalAddress,
            @Size(max = 1000)
            String notes,
            boolean active
    ) {
    }

    public record LandAdminOfficeView(
            UUID id,
            String officeName,
            String region,
            String city,
            String subCity,
            String department,
            String officialEmail,
            boolean emailVerified,
            boolean acceptsEmail,
            String phone,
            String physicalAddress,
            String notes,
            boolean active,
            UUID verifiedBy,
            Instant verifiedAt,
            Instant updatedAt
    ) {
    }

    public record AttachmentView(
            int index,
            String originalFilename,
            String contentType,
            long fileSizeBytes,
            UUID sourcePropertyDocumentId
    ) {
    }

    public record LandAdminCommunicationView(
            UUID id,
            UUID propertyVerificationId,
            UUID propertyId,
            UUID officeId,
            String officeName,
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
            String adminName,
            boolean adminConfirmed,
            List<AttachmentView> attachments,
            Instant createdAt
    ) {
    }

    public record SendLandAdminEmailRequest(
            @NotNull(message = "Land administration office ID is required")
            UUID officeId,
            @NotBlank(message = "Email subject is required")
            @Size(max = 240)
            String subject,
            @NotBlank(message = "Email body is required")
            @Size(max = 10000)
            String body,
            String threadId,
            String inReplyToMessageId,
            List<UUID> propertyDocumentIds,
            boolean adminConfirmed
    ) {
    }

    public record RecordManualCommunicationRequest(
            UUID officeId,
            @NotNull(message = "Communication channel is required")
            CommunicationChannel channel,
            @NotNull(message = "Direction is required")
            CommunicationDirection direction,
            @NotBlank(message = "Subject or summary is required")
            @Size(max = 240)
            String subject,
            @NotBlank(message = "Notes / summary details are required")
            @Size(max = 10000)
            String body,
            String officialName,
            String department,
            String referenceNumber,
            Instant contactedAt,
            List<UUID> propertyDocumentIds
    ) {
    }

    public record InboundEmailWebhookPayload(
            String fromEmail,
            String toEmail,
            String subject,
            String body,
            String messageIdHeader,
            String inReplyToHeader,
            String threadId,
            UUID propertyVerificationId,
            Instant receivedAt
    ) {
    }
}
