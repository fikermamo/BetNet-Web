package com.realestate.presentation.dto;

import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SellerDtos {

    private SellerDtos() {
    }

    public record SellerProfileRequest(
            @NotNull(message = "Seller type is required")
            SellerType sellerType,
            @Size(max = 150, message = "Display name cannot exceed 150 characters")
            String displayName,
            @Size(max = 2000, message = "Bio cannot exceed 2000 characters")
            String bio,
            @Size(max = 100, message = "Business registration number cannot exceed 100 characters")
            String businessRegistrationNumber,
            @Size(max = 100, message = "License number cannot exceed 100 characters")
            String licenseNumber
    ) {
    }

    public record SellerProfileView(
            UUID id,
            UUID userId,
            SellerType sellerType,
            String displayName,
            String bio,
            String businessRegistrationNumber,
            String licenseNumber,
            VerificationStatus verificationStatus,
            String reviewNotes,
            Instant reviewedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record SellerDocumentView(
            UUID id,
            UUID sellerId,
            DocumentType documentType,
            String originalFilename,
            String contentType,
            long fileSizeBytes,
            VerificationStatus reviewStatus,
            String rejectionReason,
            Instant submittedAt,
            Instant reviewedAt
    ) {
    }

    public record SellerAdminSummaryView(
            UUID sellerId,
            UUID userId,
            String ownerFullName,
            String ownerEmail,
            String ownerPhone,
            AccountStatus ownerAccountStatus,
            SellerType sellerType,
            String displayName,
            VerificationStatus verificationStatus,
            Instant updatedAt
    ) {
    }

    public record SellerAdminDetailView(
            SellerAdminSummaryView summary,
            SellerProfileView profile,
            List<SellerDocumentView> documents,
            List<SellerVerificationHistoryView> history
    ) {
    }

    public record SellerRequirementsView(
            SellerType sellerType,
            List<DocumentType> requiredDocumentTypes,
            List<DocumentType> uploadedDocumentTypes,
            List<DocumentType> missingDocumentTypes,
            boolean readyToSubmit
    ) {
    }

    public record SellerVerificationHistoryView(
            UUID id,
            UUID sellerId,
            VerificationStatus previousStatus,
            VerificationStatus newStatus,
            UUID actorId,
            String actorName,
            String notes,
            Instant createdAt
    ) {
    }

    public record SellerVerificationDecisionRequest(
            @NotNull(message = "Decision status is required")
            VerificationStatus decision,
            @Size(max = 2000, message = "Review notes cannot exceed 2000 characters")
            String reviewNotes
    ) {
    }
}
