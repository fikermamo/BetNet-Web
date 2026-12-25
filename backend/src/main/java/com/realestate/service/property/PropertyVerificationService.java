package com.realestate.service.property;

import com.realestate.domain.entity.PropertyVerification;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.PropertyDtos.PropertyCardView;
import com.realestate.presentation.dto.PropertyDtos.PropertyDetailView;
import com.realestate.presentation.dto.PropertyDtos.PropertyVerificationDecisionRequest;
import com.realestate.presentation.dto.PropertyDtos.PropertyVerificationQueueView;
import com.realestate.presentation.dto.PropertyDtos.PropertyVerificationView;
import com.realestate.repository.property.PropertyInspectionRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.property.PropertyVerificationRepository;
import com.realestate.repository.property.PropertyVerificationRepository.VerificationQueueRow;
import com.realestate.service.administration.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PropertyVerificationService {

    private final PropertyVerificationRepository verificationRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyInspectionRepository inspectionRepository;
    private final PropertyService propertyService;
    private final AuditService auditService;

    public PropertyVerificationService(PropertyVerificationRepository verificationRepository,
                                       PropertyRepository propertyRepository,
                                       PropertyInspectionRepository inspectionRepository,
                                       PropertyService propertyService,
                                       AuditService auditService) {
        this.verificationRepository = verificationRepository;
        this.propertyRepository = propertyRepository;
        this.inspectionRepository = inspectionRepository;
        this.propertyService = propertyService;
        this.auditService = auditService;
    }

    public PagedResponse<PropertyVerificationQueueView> listQueue(String search,
                                                                  VerificationStatus status,
                                                                  int page,
                                                                  int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<PropertyVerificationQueueView> items = verificationRepository.findQueue(search, status, safePage, safeSize)
                .stream()
                .map(this::toQueueView)
                .toList();
        long total = verificationRepository.countQueue(search, status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public PropertyDetailView getVerificationPropertyDetail(UUID verificationId) {
        PropertyVerification v = verificationRepository.findById(verificationId)
                .orElseThrow(() -> AppException.notFound("Property verification record not found"));
        return propertyService.getAdminPropertyDetail(v.propertyId());
    }

    public PagedResponse<PropertyCardView> listPropertiesForAdmin(String search,
                                                                  PropertyType propertyType,
                                                                  ListingStatus listingStatus,
                                                                  int page,
                                                                  int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<PropertyCardView> items = propertyRepository
                .findAdminListings(search, propertyType, listingStatus, safePage, safeSize)
                .stream()
                .map(row -> propertyService.toCardView(row, false))
                .toList();
        long total = propertyRepository.countAdminListings(search, propertyType, listingStatus);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    @Transactional
    public PropertyVerificationView decide(UUID reviewerId,
                                           UUID verificationId,
                                           PropertyVerificationDecisionRequest request) {
        PropertyVerification verification = verificationRepository.findById(verificationId)
                .orElseThrow(() -> AppException.notFound("Property verification record not found"));
        PropertySummaryRow summary = propertyRepository.findSummaryById(verification.propertyId())
                .orElseThrow(() -> AppException.notFound("Property not found"));

        if (summary.ownerUserId().equals(reviewerId)) {
            throw AppException.forbidden("You cannot review or approve your own property listing");
        }

        VerificationStatus decision = request.decision();
        if (decision != VerificationStatus.UNDER_REVIEW
                && decision != VerificationStatus.APPROVED
                && decision != VerificationStatus.REJECTED
                && decision != VerificationStatus.REQUIRES_MORE_INFORMATION) {
            throw AppException.badRequest("Invalid property verification decision", "decision");
        }

        String notes = (request.reviewNotes() == null || request.reviewNotes().isBlank())
                ? null
                : request.reviewNotes().trim();
        if ((decision == VerificationStatus.REJECTED || decision == VerificationStatus.REQUIRES_MORE_INFORMATION)
                && notes == null) {
            throw AppException.badRequest("Review notes are required when rejecting or requesting additional evidence", "reviewNotes");
        }

        if (decision == VerificationStatus.APPROVED
                && request.inspectionRequired()
                && !inspectionRepository.hasPassedInspection(verification.propertyId())) {
            throw AppException.badRequest("Property requires a passed physical inspection before final approval");
        }

        Instant now = Instant.now();
        Instant approvedAt = decision == VerificationStatus.APPROVED ? now : null;
        verificationRepository.updateDecision(
                verificationId, decision, reviewerId, notes, request.inspectionRequired(), approvedAt, now);

        ListingStatus nextListingStatus = switch (decision) {
            case APPROVED -> ListingStatus.APPROVED;
            case REJECTED -> ListingStatus.REJECTED;
            case REQUIRES_MORE_INFORMATION -> ListingStatus.REQUIRES_CORRECTION;
            default -> ListingStatus.PENDING_REVIEW;
        };
        propertyRepository.updateListingStatus(verification.propertyId(), nextListingStatus, now);

        auditService.record(reviewerId, "PROPERTY_VERIFICATION_DECIDED", "PROPERTY_VERIFICATION", verificationId,
                Map.of("propertyId", verification.propertyId().toString(),
                        "decision", decision.name(),
                        "inspectionRequired", request.inspectionRequired()));

        return toView(verificationRepository.findById(verificationId).orElseThrow());
    }

    @Transactional
    public PropertyVerificationView requestAdditionalInformation(UUID reviewerId, UUID propertyId, String message) {
        PropertyVerification latest = verificationRepository.findLatestByPropertyId(propertyId)
                .orElseThrow(() -> AppException.notFound("Property has no verification submission"));
        return decide(reviewerId, latest.id(), new PropertyVerificationDecisionRequest(
                VerificationStatus.REQUIRES_MORE_INFORMATION, latest.inspectionRequired(), message));
    }

    @Transactional
    public PropertyDetailView updateAdminListingStatus(UUID adminId,
                                                       UUID propertyId,
                                                       ListingStatus targetStatus,
                                                       String reason) {
        PropertySummaryRow row = propertyRepository.findSummaryById(propertyId)
                .orElseThrow(() -> AppException.notFound("Property not found"));

        if (targetStatus != ListingStatus.SUSPENDED
                && targetStatus != ListingStatus.HIDDEN
                && targetStatus != ListingStatus.APPROVED
                && targetStatus != ListingStatus.PUBLISHED) {
            throw AppException.badRequest("Unsupported administrative listing status: " + targetStatus);
        }
        if (targetStatus == ListingStatus.PUBLISHED) {
            propertyService.assertPublishEligible(row);
        }

        Instant now = Instant.now();
        propertyRepository.updateListingStatus(propertyId, targetStatus, now);
        auditService.record(adminId, "ADMIN_PROPERTY_STATUS_CHANGED", "PROPERTY", propertyId,
                Map.of("newStatus", targetStatus.name(), "reason", reason == null ? "" : reason));
        return propertyService.getAdminPropertyDetail(propertyId);
    }

    private PropertyVerificationQueueView toQueueView(VerificationQueueRow row) {
        PropertyVerification pv = row.verification();
        return new PropertyVerificationQueueView(
                pv.id(),
                pv.propertyId(),
                row.propertyTitle(),
                row.propertyType(),
                row.listingType(),
                row.price(),
                row.currency(),
                row.city(),
                row.ownerFullName(),
                pv.verificationStatus(),
                pv.inspectionRequired(),
                pv.reviewNotes(),
                pv.updatedAt()
        );
    }

    private PropertyVerificationView toView(PropertyVerification pv) {
        return new PropertyVerificationView(
                pv.id(),
                pv.propertyId(),
                pv.verificationStatus(),
                pv.reviewerId(),
                pv.reviewNotes(),
                pv.inspectionRequired(),
                pv.approvedAt(),
                pv.createdAt(),
                pv.updatedAt()
        );
    }
}
