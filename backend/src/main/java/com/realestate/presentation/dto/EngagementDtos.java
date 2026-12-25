package com.realestate.presentation.dto;

import com.realestate.domain.enums.AppointmentStatus;
import com.realestate.domain.enums.InquiryStatus;
import com.realestate.domain.enums.NotificationType;
import com.realestate.domain.enums.ReportStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class EngagementDtos {

    private EngagementDtos() {
    }

    public record CreateInquiryRequest(
            @NotNull(message = "Property ID is required")
            UUID propertyId,
            @Size(max = 200)
            String subject,
            @NotBlank(message = "Initial message is required")
            @Size(min = 5, max = 2000, message = "Message must be between 5 and 2000 characters")
            String message
    ) {
    }

    public record UpdateInquiryStatusRequest(
            @NotNull(message = "Inquiry status is required")
            InquiryStatus inquiryStatus
    ) {
    }

    public record InquiryView(
            UUID id,
            UUID buyerId,
            String buyerName,
            UUID sellerId,
            UUID sellerOwnerUserId,
            String sellerName,
            UUID propertyId,
            String propertyTitle,
            String propertyCity,
            UUID conversationId,
            String subject,
            InquiryStatus inquiryStatus,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record SendMessageRequest(
            @NotBlank(message = "Message content is required")
            @Size(max = 4000, message = "Message cannot exceed 4000 characters")
            String content
    ) {
    }

    public record MessageView(
            UUID id,
            UUID conversationId,
            UUID senderId,
            String senderName,
            String content,
            Instant sentAt,
            Instant readAt
    ) {
    }

    public record ConversationDetailView(
            InquiryView inquiry,
            List<MessageView> messages
    ) {
    }

    public record CreateAppointmentRequest(
            @NotNull(message = "Inquiry ID is required")
            UUID inquiryId,
            @NotNull(message = "Start time is required")
            Instant requestedStartAt,
            @NotNull(message = "End time is required")
            Instant requestedEndAt,
            @Size(max = 255)
            String meetingLocation,
            @Size(max = 1000)
            String notes
    ) {
    }

    public record RespondAppointmentRequest(
            @NotNull(message = "Decision status is required")
            AppointmentStatus appointmentStatus,
            Instant proposedStartAt,
            Instant proposedEndAt,
            @Size(max = 255)
            String meetingLocation,
            @Size(max = 1000)
            String responseMessage
    ) {
    }

    public record AppointmentView(
            UUID id,
            UUID inquiryId,
            UUID propertyId,
            String propertyTitle,
            String propertyCity,
            UUID buyerId,
            String buyerName,
            UUID sellerOwnerUserId,
            String sellerName,
            Instant requestedStartAt,
            Instant requestedEndAt,
            AppointmentStatus appointmentStatus,
            String meetingLocation,
            String sellerResponse,
            UUID cancelledByUserId,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record NotificationView(
            UUID id,
            UUID userId,
            NotificationType notificationType,
            String title,
            String message,
            boolean read,
            Instant createdAt,
            Instant readAt
    ) {
    }

    public record AdminNotificationView(
            UUID id,
            UUID userId,
            String recipientName,
            String recipientEmail,
            NotificationType notificationType,
            String title,
            String message,
            boolean read,
            Instant createdAt
    ) {
    }

    public record CreateReportRequest(
            UUID propertyId,
            UUID reportedUserId,
            @NotBlank(message = "Reason is required")
            @Size(max = 100)
            String reason,
            @NotBlank(message = "Description is required")
            @Size(min = 10, max = 3000, message = "Description must be between 10 and 3000 characters")
            String description
    ) {
    }

    public record ResolveReportRequest(
            @NotNull(message = "Report status is required")
            ReportStatus reportStatus,
            @NotBlank(message = "Resolution summary is required")
            @Size(max = 2000)
            String resolution,
            boolean suspendProperty
    ) {
    }

    public record ReportView(
            UUID id,
            UUID reporterId,
            String reporterName,
            UUID propertyId,
            String propertyTitle,
            UUID reportedUserId,
            String reportedUserName,
            String reason,
            String description,
            ReportStatus reportStatus,
            String resolution,
            UUID reviewerId,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record AuditLogView(
            UUID id,
            UUID actorId,
            String action,
            String entityType,
            UUID entityId,
            String metadataJson,
            Instant createdAt
    ) {
    }

    public record AdminDashboardSummaryView(
            long totalUsers,
            long pendingSellerVerifications,
            long pendingPropertyVerifications,
            long pendingInspections,
            long totalPublishedProperties,
            long activeSubscriptions,
            long gracePeriodSubscriptions,
            long totalPayments,
            BigDecimal confirmedRevenue,
            long pendingReports,
            long openInquiries,
            long upcomingAppointments
    ) {
    }
}
