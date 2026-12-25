package com.realestate.service.seller;

import com.realestate.config.AppProperties;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.SellerVerificationDocument;
import com.realestate.domain.entity.SellerVerificationHistory;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.RoleName;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.SellerDtos.SellerAdminDetailView;
import com.realestate.presentation.dto.SellerDtos.SellerAdminSummaryView;
import com.realestate.presentation.dto.SellerDtos.SellerDocumentView;
import com.realestate.presentation.dto.SellerDtos.SellerProfileRequest;
import com.realestate.presentation.dto.SellerDtos.SellerProfileView;
import com.realestate.presentation.dto.SellerDtos.SellerRequirementsView;
import com.realestate.presentation.dto.SellerDtos.SellerVerificationDecisionRequest;
import com.realestate.presentation.dto.SellerDtos.SellerVerificationHistoryView;
import com.realestate.repository.seller.SellerDocumentRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.seller.SellerProfileRepository.SellerAdminRow;
import com.realestate.repository.seller.SellerVerificationHistoryRepository;
import com.realestate.repository.user.RoleRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.auth.CredentialValidator;
import com.realestate.service.seller.FileStorageService;
import com.realestate.service.seller.FileStorageService.StoredFile;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class SellerService {

    public record AuthorizedDocumentDownload(
            SellerVerificationDocument metadata,
            Resource resource
    ) {
    }

    private final SellerProfileRepository sellerProfileRepository;
    private final SellerDocumentRepository sellerDocumentRepository;
    private final SellerVerificationHistoryRepository historyRepository;
    private final RoleRepository roleRepository;
    private final FileStorageService fileStorageService;
    private final AppProperties appProperties;
    private final AuditService auditService;

    public SellerService(SellerProfileRepository sellerProfileRepository,
                         SellerDocumentRepository sellerDocumentRepository,
                         SellerVerificationHistoryRepository historyRepository,
                         RoleRepository roleRepository,
                         FileStorageService fileStorageService,
                         AppProperties appProperties,
                         AuditService auditService) {
        this.sellerProfileRepository = sellerProfileRepository;
        this.sellerDocumentRepository = sellerDocumentRepository;
        this.historyRepository = historyRepository;
        this.roleRepository = roleRepository;
        this.fileStorageService = fileStorageService;
        this.appProperties = appProperties;
        this.auditService = auditService;
    }

    @Transactional
    public SellerProfileView createOrUpdateProfile(UUID userId, SellerProfileRequest request) {
        String cleanDisplayName = trimToNull(request.displayName());
        if (cleanDisplayName == null || cleanDisplayName.length() < 2 || cleanDisplayName.length() > 120) {
            throw AppException.badRequest("Display name must be between 2 and 120 characters.", "displayName");
        }
        if (request.sellerType() == SellerType.OWNER || request.sellerType() == SellerType.AUTHORIZED_REPRESENTATIVE) {
            cleanDisplayName = CredentialValidator.validateFullName(cleanDisplayName, "displayName");
        }
        Instant now = Instant.now();
        roleRepository.assignRole(userId, RoleName.SELLER, now);

        Optional<SellerProfile> existingOpt = sellerProfileRepository.findByUserId(userId);
        if (existingOpt.isEmpty()) {
            SellerProfile created = new SellerProfile(
                    UUID.randomUUID(),
                    userId,
                    request.sellerType(),
                    cleanDisplayName,
                    trimToNull(request.bio()),
                    trimToNull(request.businessRegistrationNumber()),
                    trimToNull(request.licenseNumber()),
                    VerificationStatus.NOT_SUBMITTED,
                    null,
                    null,
                    null,
                    now,
                    now
            );
            sellerProfileRepository.insert(created);
            historyRepository.insert(new SellerVerificationHistory(
                    UUID.randomUUID(),
                    created.id(),
                    null,
                    VerificationStatus.NOT_SUBMITTED,
                    userId,
                    "Seller profile created (" + created.sellerType().name() + ")",
                    now
            ));
            auditService.record(userId, "SELLER_PROFILE_CREATED", "SELLER_PROFILE", created.id(),
                    Map.of("sellerType", created.sellerType().name()));
            return toProfileView(created);
        }

        SellerProfile existing = existingOpt.get();
        SellerProfile updated = new SellerProfile(
                existing.id(),
                existing.userId(),
                request.sellerType(),
                trimToNull(request.displayName()),
                trimToNull(request.bio()),
                trimToNull(request.businessRegistrationNumber()),
                trimToNull(request.licenseNumber()),
                existing.verificationStatus(),
                existing.reviewNotes(),
                existing.reviewedBy(),
                existing.reviewedAt(),
                existing.createdAt(),
                now
        );
        sellerProfileRepository.updateDetails(updated);
        auditService.record(userId, "SELLER_PROFILE_UPDATED", "SELLER_PROFILE", updated.id(), Map.of());
        return toProfileView(updated);
    }

    public Optional<SellerProfileView> findMyProfile(UUID userId) {
        return sellerProfileRepository.findByUserId(userId).map(this::toProfileView);
    }

    public SellerProfileView getMyProfile(UUID userId) {
        return findMyProfile(userId)
                .orElseThrow(() -> AppException.notFound("Seller profile has not been created yet"));
    }

    public List<SellerDocumentView> getMyDocuments(UUID userId) {
        SellerProfile profile = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.notFound("Seller profile has not been created yet"));
        return sellerDocumentRepository.findBySellerId(profile.id()).stream()
                .map(this::toDocumentView)
                .toList();
    }

    @Transactional
    public SellerDocumentView uploadVerificationDocument(UUID userId,
                                                         DocumentType documentType,
                                                         MultipartFile file) {
        if (documentType == null) {
            throw AppException.badRequest("Document type is required", "documentType");
        }
        SellerProfile profile = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.badRequest("Complete seller profile details before uploading verification documents"));

        StoredFile stored = fileStorageService.storeSellerDocument(profile.id(), file);
        Instant now = Instant.now();
        SellerVerificationDocument doc = new SellerVerificationDocument(
                UUID.randomUUID(),
                profile.id(),
                documentType,
                stored.sanitizedFilename(),
                stored.detectedContentType(),
                stored.fileSizeBytes(),
                stored.privateFileKey(),
                VerificationStatus.PENDING,
                null,
                null,
                now,
                null,
                now
        );
        sellerDocumentRepository.insert(doc);

        auditService.record(userId, "SELLER_DOCUMENT_SUBMITTED", "SELLER_VERIFICATION_DOCUMENT", doc.id(),
                Map.of("sellerId", profile.id().toString(), "documentType", documentType.name()));
        return toDocumentView(doc);
    }

    @Transactional
    public SellerDocumentView replaceVerificationDocument(UUID userId,
                                                          UUID documentId,
                                                          MultipartFile file) {
        OwnedModifiableDocument owned = loadOwnedModifiableDocument(userId, documentId);
        SellerProfile profile = owned.profile();
        SellerVerificationDocument existing = owned.document();

        StoredFile stored = fileStorageService.storeSellerDocument(profile.id(), file);
        Instant now = Instant.now();
        SellerVerificationDocument replacement = new SellerVerificationDocument(
                UUID.randomUUID(),
                profile.id(),
                existing.documentType(),
                stored.sanitizedFilename(),
                stored.detectedContentType(),
                stored.fileSizeBytes(),
                stored.privateFileKey(),
                VerificationStatus.PENDING,
                null,
                null,
                now,
                null,
                now
        );
        sellerDocumentRepository.insert(replacement);
        sellerDocumentRepository.deleteByIdAndSellerId(existing.id(), profile.id());
        fileStorageService.deleteIfExists(existing.privateFileKey());

        auditService.record(userId, "SELLER_DOCUMENT_REPLACED", "SELLER_VERIFICATION_DOCUMENT", replacement.id(),
                Map.of("sellerId", profile.id().toString(),
                        "replacedDocumentId", existing.id().toString(),
                        "documentType", existing.documentType().name()));
        return toDocumentView(replacement);
    }

    @Transactional
    public void deleteVerificationDocument(UUID userId, UUID documentId) {
        OwnedModifiableDocument owned = loadOwnedModifiableDocument(userId, documentId);
        SellerProfile profile = owned.profile();
        SellerVerificationDocument existing = owned.document();

        sellerDocumentRepository.deleteByIdAndSellerId(existing.id(), profile.id());
        fileStorageService.deleteIfExists(existing.privateFileKey());

        auditService.record(userId, "SELLER_DOCUMENT_DELETED", "SELLER_VERIFICATION_DOCUMENT", existing.id(),
                Map.of("sellerId", profile.id().toString(),
                        "documentType", existing.documentType().name()));
    }

    private OwnedModifiableDocument loadOwnedModifiableDocument(UUID userId, UUID documentId) {
        SellerProfile profile = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.notFound("Seller profile has not been created yet"));
        if (profile.verificationStatus() == VerificationStatus.APPROVED) {
            throw AppException.badRequest("Approved seller verification documents cannot be modified or removed");
        }
        SellerVerificationDocument doc = sellerDocumentRepository.findById(documentId)
                .orElseThrow(() -> AppException.notFound("Verification document not found"));
        if (!doc.sellerId().equals(profile.id())) {
            throw AppException.forbidden("You are not authorized to modify this verification document");
        }
        return new OwnedModifiableDocument(profile, doc);
    }

    private record OwnedModifiableDocument(SellerProfile profile, SellerVerificationDocument document) {
    }

    public Map<SellerType, List<DocumentType>> getAllRequirements() {
        Map<SellerType, List<DocumentType>> result = new EnumMap<>(SellerType.class);
        for (SellerType type : SellerType.values()) {
            result.put(type, requiredDocsFor(type));
        }
        return result;
    }

    public SellerRequirementsView getRequirementsSummary(UUID userId, SellerType requestedType) {
        Optional<SellerProfile> profileOpt = sellerProfileRepository.findByUserId(userId);
        SellerType effectiveType = profileOpt.map(SellerProfile::sellerType)
                .orElse(requestedType != null ? requestedType : SellerType.OWNER);
        List<DocumentType> required = requiredDocsFor(effectiveType);

        List<DocumentType> uploaded = profileOpt
                .map(p -> sellerDocumentRepository.findBySellerId(p.id()).stream()
                        .map(SellerVerificationDocument::documentType)
                        .distinct()
                        .toList())
                .orElse(List.of());

        List<DocumentType> missing = required.stream()
                .filter(req -> !isRequirementSatisfied(req, uploaded))
                .toList();

        boolean ready = profileOpt.isPresent() && missing.isEmpty();
        return new SellerRequirementsView(effectiveType, required, uploaded, missing, ready);
    }

    public List<SellerVerificationHistoryView> getMyVerificationHistory(UUID userId) {
        return sellerProfileRepository.findByUserId(userId)
                .map(profile -> historyRepository.findBySellerId(profile.id()))
                .orElse(List.of());
    }

    @Transactional
    public SellerProfileView submitVerificationApplication(UUID userId) {
        SellerProfile profile = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.badRequest("Complete seller profile details before submitting verification"));

        if (profile.verificationStatus() == VerificationStatus.APPROVED) {
            return toProfileView(profile);
        }

        SellerRequirementsView reqs = getRequirementsSummary(userId, profile.sellerType());
        if (!reqs.missingDocumentTypes().isEmpty()) {
            throw AppException.badRequest(
                    "Upload all required verification documents before submitting: " + reqs.missingDocumentTypes(),
                    "documents");
        }

        Instant now = Instant.now();
        VerificationStatus previous = profile.verificationStatus();
        sellerProfileRepository.updateVerificationDecision(
                profile.id(),
                VerificationStatus.PENDING,
                profile.reviewNotes(),
                profile.reviewedBy(),
                now
        );
        historyRepository.insert(new SellerVerificationHistory(
                UUID.randomUUID(),
                profile.id(),
                previous,
                VerificationStatus.PENDING,
                userId,
                "Seller verification application submitted",
                now
        ));
        auditService.record(userId, "SELLER_VERIFICATION_SUBMITTED", "SELLER_PROFILE", profile.id(),
                Map.of("sellerType", profile.sellerType().name()));
        return toProfileView(sellerProfileRepository.findById(profile.id()).orElseThrow());
    }

    public PagedResponse<SellerAdminSummaryView> listSellersForAdmin(String search,
                                                                     VerificationStatus status,
                                                                     SellerType sellerType,
                                                                     int page,
                                                                     int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<SellerAdminSummaryView> items = sellerProfileRepository
                .findSellers(search, status, sellerType, safePage, safeSize)
                .stream()
                .map(this::toAdminSummary)
                .toList();
        long total = sellerProfileRepository.countSellers(search, status, sellerType);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public SellerAdminDetailView getSellerDetailForAdmin(UUID sellerId) {
        SellerAdminRow row = sellerProfileRepository.findAdminRowById(sellerId)
                .orElseThrow(() -> AppException.notFound("Seller verification record not found"));

        List<SellerDocumentView> docs = sellerDocumentRepository.findBySellerId(sellerId).stream()
                .map(this::toDocumentView)
                .toList();
        List<SellerVerificationHistoryView> history = historyRepository.findBySellerId(sellerId);
        return new SellerAdminDetailView(toAdminSummary(row), toProfileView(row.profile()), docs, history);
    }

    @Transactional
    public SellerProfileView decideVerification(UUID reviewerId,
                                                UUID sellerId,
                                                SellerVerificationDecisionRequest request) {
        SellerProfile profile = sellerProfileRepository.findById(sellerId)
                .orElseThrow(() -> AppException.notFound("Seller profile not found"));

        if (profile.userId().equals(reviewerId)) {
            throw AppException.forbidden("You cannot review or approve your own seller verification");
        }

        VerificationStatus decision = request.decision();
        if (decision != VerificationStatus.UNDER_REVIEW
                && decision != VerificationStatus.APPROVED
                && decision != VerificationStatus.REJECTED
                && decision != VerificationStatus.REQUIRES_MORE_INFORMATION) {
            throw AppException.badRequest("Invalid verification review decision", "decision");
        }

        String notes = trimToNull(request.reviewNotes());
        if ((decision == VerificationStatus.REJECTED || decision == VerificationStatus.REQUIRES_MORE_INFORMATION)
                && notes == null) {
            throw AppException.badRequest("Review notes explaining the reason are required", "reviewNotes");
        }

        if (decision == VerificationStatus.APPROVED && sellerDocumentRepository.countBySellerId(sellerId) == 0) {
            throw AppException.badRequest("Seller must have at least one verification document before approval");
        }

        Instant now = Instant.now();
        VerificationStatus previous = profile.verificationStatus();
        sellerProfileRepository.updateVerificationDecision(sellerId, decision, notes, reviewerId, now);

        for (SellerVerificationDocument doc : sellerDocumentRepository.findBySellerId(sellerId)) {
            if (doc.reviewStatus() == VerificationStatus.PENDING || doc.reviewStatus() == VerificationStatus.UNDER_REVIEW) {
                sellerDocumentRepository.updateReviewDecision(doc.id(), decision, reviewerId, notes, now);
            }
        }

        historyRepository.insert(new SellerVerificationHistory(
                UUID.randomUUID(),
                sellerId,
                previous,
                decision,
                reviewerId,
                notes != null ? notes : "Status changed to " + decision.name(),
                now
        ));

        auditService.record(reviewerId, "SELLER_VERIFICATION_DECIDED", "SELLER_PROFILE", sellerId,
                Map.of("decision", decision.name()));
        return toProfileView(sellerProfileRepository.findById(sellerId).orElseThrow());
    }

    private List<DocumentType> requiredDocsFor(SellerType type) {
        List<DocumentType> configured = appProperties.getSellerVerification().getRequiredDocuments().get(type);
        if (configured != null && !configured.isEmpty()) {
            return configured;
        }
        return List.of(DocumentType.NATIONAL_ID);
    }

    private boolean isRequirementSatisfied(DocumentType required, List<DocumentType> uploaded) {
        if (uploaded.contains(required)) {
            return true;
        }
        // Accept Passport cleanly wherever National ID is required for personal identity verification.
        return required == DocumentType.NATIONAL_ID && uploaded.contains(DocumentType.PASSPORT);
    }

    public AuthorizedDocumentDownload loadDocumentForDownload(UUID actorId,
                                                            Set<AdminPermissionCode> permissions,
                                                            UUID documentId) {
        SellerVerificationDocument doc = sellerDocumentRepository.findById(documentId)
                .orElseThrow(() -> AppException.notFound("Verification document not found"));
        SellerProfile profile = sellerProfileRepository.findById(doc.sellerId())
                .orElseThrow(() -> AppException.notFound("Seller profile not found"));

        boolean isOwner = profile.userId().equals(actorId);
        boolean isReviewer = permissions.contains(AdminPermissionCode.REVIEW_SELLER);
        if (!isOwner && !isReviewer) {
            throw AppException.forbidden("You are not authorized to access this private verification document");
        }

        return new AuthorizedDocumentDownload(doc, fileStorageService.loadAsResource(doc.privateFileKey()));
    }

    private SellerProfileView toProfileView(SellerProfile profile) {
        return new SellerProfileView(
                profile.id(),
                profile.userId(),
                profile.sellerType(),
                profile.displayName(),
                profile.bio(),
                profile.businessRegistrationNumber(),
                profile.licenseNumber(),
                profile.verificationStatus(),
                profile.reviewNotes(),
                profile.reviewedAt(),
                profile.createdAt(),
                profile.updatedAt()
        );
    }

    private SellerDocumentView toDocumentView(SellerVerificationDocument doc) {
        return new SellerDocumentView(
                doc.id(),
                doc.sellerId(),
                doc.documentType(),
                doc.originalFilename(),
                doc.contentType(),
                doc.fileSizeBytes(),
                doc.reviewStatus(),
                doc.rejectionReason(),
                doc.submittedAt(),
                doc.reviewedAt()
        );
    }

    private SellerAdminSummaryView toAdminSummary(SellerAdminRow row) {
        SellerProfile p = row.profile();
        return new SellerAdminSummaryView(
                p.id(),
                p.userId(),
                row.ownerFullName(),
                row.ownerEmail(),
                row.ownerPhone(),
                row.ownerAccountStatus(),
                p.sellerType(),
                p.displayName(),
                p.verificationStatus(),
                p.updatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
