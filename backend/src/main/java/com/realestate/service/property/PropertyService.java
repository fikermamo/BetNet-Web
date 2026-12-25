package com.realestate.service.property;

import com.realestate.config.AppProperties;
import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.PropertyDocument;
import com.realestate.domain.entity.PropertyImage;
import com.realestate.domain.entity.PropertyVerification;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.PropertyDtos.ImageOrderItem;
import com.realestate.presentation.dto.PropertyDtos.PropertyCardView;
import com.realestate.presentation.dto.PropertyDtos.PropertyDetailView;
import com.realestate.presentation.dto.PropertyDtos.PropertyDocumentView;
import com.realestate.presentation.dto.PropertyDtos.PropertyImageView;
import com.realestate.presentation.dto.PropertyDtos.PropertyRequest;
import com.realestate.presentation.dto.PropertyDtos.PropertyVerificationView;
import com.realestate.presentation.dto.PropertyDtos.PublicSellerCatalogView;
import com.realestate.presentation.dto.PropertyDtos.ReorderImagesRequest;
import com.realestate.presentation.dto.PropertyDtos.SearchSuggestionsView;
import com.realestate.presentation.dto.PropertyDtos.SellerStatsView;
import com.realestate.repository.property.FavoriteRepository;
import com.realestate.repository.property.PropertyInspectionRepository;
import com.realestate.repository.property.PropertyMediaRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.property.PropertyRepository.SearchCriteria;
import com.realestate.repository.property.PropertyVerificationRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.agreement.AgreementService;
import com.realestate.service.auth.CredentialValidator;
import com.realestate.service.seller.FileStorageService;
import com.realestate.service.seller.FileStorageService.StoredFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class PropertyService {

    public record AuthorizedPropertyImage(PropertyImage metadata, Resource resource) {
    }

    public record AuthorizedPropertyDocument(PropertyDocument metadata, Resource resource) {
    }

    private final PropertyRepository propertyRepository;
    private final PropertyMediaRepository mediaRepository;
    private final PropertyVerificationRepository verificationRepository;
    private final PropertyInspectionRepository inspectionRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final UserRepository userRepository;
    private final FavoriteRepository favoriteRepository;
    private final FileStorageService storageService;
    private final SubscriptionEligibilityPort subscriptionEligibility;
    private final AuditService auditService;
    private final AppProperties appProperties;
    private AgreementService agreementService;

    @Autowired(required = false)
    public void setAgreementService(AgreementService agreementService) {
        this.agreementService = agreementService;
    }

    public PropertyService(PropertyRepository propertyRepository,
                           PropertyMediaRepository mediaRepository,
                           PropertyVerificationRepository verificationRepository,
                           PropertyInspectionRepository inspectionRepository,
                           SellerProfileRepository sellerProfileRepository,
                           UserRepository userRepository,
                           FavoriteRepository favoriteRepository,
                           FileStorageService storageService,
                           SubscriptionEligibilityPort subscriptionEligibility,
                           AuditService auditService,
                           AppProperties appProperties) {
        this.propertyRepository = propertyRepository;
        this.mediaRepository = mediaRepository;
        this.verificationRepository = verificationRepository;
        this.inspectionRepository = inspectionRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.userRepository = userRepository;
        this.favoriteRepository = favoriteRepository;
        this.storageService = storageService;
        this.subscriptionEligibility = subscriptionEligibility;
        this.auditService = auditService;
        this.appProperties = appProperties;
    }

    public PagedResponse<PropertyCardView> searchPublicProperties(SearchCriteria criteria,
                                                                  UUID viewerUserId,
                                                                  int page,
                                                                  int size) {
        if (criteria.minPrice() != null && criteria.minPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw AppException.badRequest("Minimum price cannot be negative.", "minPrice");
        }
        if (criteria.maxPrice() != null && criteria.maxPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw AppException.badRequest("Maximum price cannot be negative.", "maxPrice");
        }
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.maxPrice().compareTo(criteria.minPrice()) < 0) {
            throw AppException.badRequest("Maximum price must be greater than or equal to minimum price.", "maxPrice");
        }
        if (criteria.listingType() != null && criteria.listingType() != ListingType.FOR_SALE) {
            throw AppException.badRequest("BetNet supports property sales only.", "listingType");
        }
        SearchCriteria saleCriteria = new SearchCriteria(
                criteria.query(), criteria.city(), criteria.propertyType(), ListingType.FOR_SALE,
                criteria.minPrice(), criteria.maxPrice(), criteria.minBedrooms(), criteria.minBathrooms(),
                criteria.minArea(), criteria.sellerId(), criteria.sort());
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        Set<UUID> favoriteIds = viewerUserId == null
                ? Set.of()
                : favoriteRepository.findFavoritePropertyIds(viewerUserId);

        if (PropertySearchMatcher.hasTextFilter(saleCriteria)) {
            List<PropertySummaryRow> candidates = propertyRepository.findPublicStructuredMatches(saleCriteria);
            List<PropertySummaryRow> ranked = PropertySearchMatcher.rankAndFilter(candidates, saleCriteria);
            int fromIndex = Math.min(safePage * safeSize, ranked.size());
            int toIndex = Math.min(fromIndex + safeSize, ranked.size());
            List<PropertyCardView> items = ranked.subList(fromIndex, toIndex).stream()
                    .map(row -> toCardView(row, favoriteIds.contains(row.property().id())))
                    .toList();
            return PagedResponse.of(items, safePage, safeSize, ranked.size());
        }

        List<PropertyCardView> items = propertyRepository.findPublicListings(saleCriteria, safePage, safeSize)
                .stream()
                .map(row -> toCardView(row, favoriteIds.contains(row.property().id())))
                .toList();
        long total = propertyRepository.countPublicListings(saleCriteria);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public SearchSuggestionsView getPublicSearchSuggestions(String query, int limit) {
        SearchCriteria allPublic = new SearchCriteria(null, null, null, ListingType.FOR_SALE, null, null, null, null, null, null, "newest");
        List<PropertySummaryRow> eligible = propertyRepository.findPublicStructuredMatches(allPublic);
        return PropertySearchMatcher.buildSuggestions(eligible, query, limit);
    }

    public PropertyDetailView getPublicPropertyDetail(UUID propertyId, UUID viewerUserId) {
        PropertySummaryRow row = propertyRepository.findPublicSummaryById(propertyId)
                .orElseThrow(() -> AppException.notFound("Property listing not found or not publicly available"));
        boolean favorited = viewerUserId != null && favoriteRepository.exists(viewerUserId, propertyId);
        List<PropertyImageView> images = mediaRepository.findImagesByPropertyId(propertyId).stream()
                .map(this::toImageView)
                .toList();
        PropertyVerificationView latest = verificationRepository.findLatestByPropertyId(propertyId)
                .map(this::toVerificationView)
                .orElse(null);

        // Public endpoints never expose private supporting documents or reviewer identity.
        return toDetailView(row, favorited, images, List.of(), latest, List.of());
    }

    public List<PropertyCardView> getSimilarPublicProperties(UUID propertyId, UUID viewerUserId) {
        PropertySummaryRow row = propertyRepository.findPublicSummaryById(propertyId)
                .orElseThrow(() -> AppException.notFound("Property listing not found"));
        Set<UUID> favoriteIds = viewerUserId == null
                ? Set.of()
                : favoriteRepository.findFavoritePropertyIds(viewerUserId);
        return propertyRepository.findSimilarPublicProperties(
                        propertyId, row.property().propertyType(), row.property().city(), 3)
                .stream()
                .map(similar -> toCardView(similar, favoriteIds.contains(similar.property().id())))
                .toList();
    }

    public PublicSellerCatalogView getPublicSellerCatalog(UUID userId, UUID viewerUserId) {
        User user = userRepository.findById(userId)
                .filter(u -> u.accountStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> AppException.notFound("Seller profile not found"));

        SellerProfile seller = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.notFound("Seller profile not found"));
        boolean approved = seller.verificationStatus() == VerificationStatus.APPROVED;

        List<PropertyCardView> activeListings = approved
                ? searchPublicProperties(
                new SearchCriteria(null, null, null, null, null, null, null, null, null, seller.id(), "newest"),
                viewerUserId, 0, 24).items()
                : List.of();

        return new PublicSellerCatalogView(
                user.id(),
                user.fullName(),
                approved,
                approved ? seller.displayName() : null,
                approved ? seller.sellerType() : null,
                approved ? seller.bio() : null,
                activeListings
        );
    }

    @Transactional
    public PropertyDetailView createDraft(UUID userId, PropertyRequest request) {
        SellerProfile seller = requireSellerProfile(userId);
        Instant now = Instant.now();
        UUID propertyId = UUID.randomUUID();

        Property created = buildProperty(propertyId, seller.id(), request, ListingStatus.DRAFT, now, now);
        propertyRepository.insert(created);
        auditService.record(userId, "PROPERTY_DRAFT_CREATED", "PROPERTY", propertyId,
                Map.of("propertyType", created.propertyType().name(), "listingType", created.listingType().name()));
        return getOwnedPropertyDetail(userId, propertyId);
    }

    public PagedResponse<PropertyCardView> listMyProperties(UUID userId,
                                                            ListingStatus status,
                                                            int page,
                                                            int size) {
        SellerProfile seller = requireSellerProfile(userId);
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        List<PropertyCardView> items = propertyRepository.findSellerListings(seller.id(), status, safePage, safeSize)
                .stream()
                .map(row -> toCardView(row, false))
                .toList();
        long total = propertyRepository.countSellerListings(seller.id(), status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public SellerStatsView getSellerStats(UUID userId) {
        return sellerProfileRepository.findByUserId(userId)
                .map(seller -> {
                    long total = propertyRepository.countSellerListings(seller.id(), null);
                    long published = propertyRepository.countSellerListings(seller.id(), ListingStatus.PUBLISHED);
                    long pending = propertyRepository.countSellerListings(seller.id(), ListingStatus.PENDING_REVIEW);
                    long draft = propertyRepository.countSellerListings(seller.id(), ListingStatus.DRAFT);
                    long rejectedOrChanges = propertyRepository.countSellerListings(seller.id(), ListingStatus.REJECTED)
                            + propertyRepository.countSellerListings(seller.id(), ListingStatus.REQUIRES_CORRECTION);
                    return new SellerStatsView(total, published, pending, draft, rejectedOrChanges);
                })
                .orElse(new SellerStatsView(0L, 0L, 0L, 0L, 0L));
    }

    public PropertyDetailView getOwnedPropertyDetail(UUID userId, UUID propertyId) {
        PropertySummaryRow row = requireOwnedSummary(userId, propertyId);
        return assemblePrivateDetail(row);
    }

    public PropertyDetailView getAdminPropertyDetail(UUID propertyId) {
        PropertySummaryRow row = propertyRepository.findSummaryById(propertyId)
                .orElseThrow(() -> AppException.notFound("Property not found"));
        return assemblePrivateDetail(row);
    }

    @Transactional
    public PropertyDetailView updateProperty(UUID userId, UUID propertyId, PropertyRequest request) {
        PropertySummaryRow existingRow = requireOwnedSummary(userId, propertyId);
        Property existing = existingRow.property();

        if (existing.listingStatus() == ListingStatus.SUSPENDED) {
            throw AppException.forbidden("Suspended listings cannot be edited until restored by an administrator");
        }

        boolean criticalChange = hasCriticalChanges(existing, request);
        ListingStatus nextStatus = existing.listingStatus();
        if (criticalChange && (existing.listingStatus() == ListingStatus.PUBLISHED
                || existing.listingStatus() == ListingStatus.APPROVED)) {
            // FR-07: Material edits to verified listings require re-verification before publication.
            nextStatus = ListingStatus.DRAFT;
        } else if (existing.listingStatus() == ListingStatus.REQUIRES_CORRECTION
                || existing.listingStatus() == ListingStatus.REJECTED) {
            nextStatus = ListingStatus.DRAFT;
        }

        Instant now = Instant.now();
        Property updated = buildProperty(existing.id(), existing.sellerId(), request, nextStatus, existing.createdAt(), now);
        propertyRepository.update(updated);

        auditService.record(userId, "PROPERTY_UPDATED", "PROPERTY", propertyId,
                Map.of("reverificationTriggered", criticalChange && nextStatus == ListingStatus.DRAFT));
        return getOwnedPropertyDetail(userId, propertyId);
    }

    @Transactional
    public void deleteDraft(UUID userId, UUID propertyId) {
        PropertySummaryRow existingRow = requireOwnedSummary(userId, propertyId);
        ListingStatus status = existingRow.property().listingStatus();
        if (status != ListingStatus.DRAFT && status != ListingStatus.REJECTED) {
            throw AppException.badRequest("Only draft or rejected properties can be deleted; mark active listings unavailable instead");
        }
        List<PropertyImage> images = mediaRepository.findImagesByPropertyId(propertyId);
        List<PropertyDocument> docs = mediaRepository.findDocumentsByPropertyId(propertyId);
        propertyRepository.deleteById(propertyId);
        images.forEach(img -> storageService.deleteIfExists(img.storageKey()));
        docs.forEach(doc -> storageService.deleteIfExists(doc.privateFileKey()));
        auditService.record(userId, "PROPERTY_DELETED", "PROPERTY", propertyId, Map.of());
    }

    @Transactional
    public PropertyDetailView submitForReview(UUID userId, UUID propertyId) {
        PropertySummaryRow row = requireOwnedSummary(userId, propertyId);
        Property property = row.property();
        if (property.listingStatus() == ListingStatus.SUSPENDED) {
            throw AppException.forbidden("Suspended properties cannot be submitted for verification");
        }
        if (property.listingStatus() == ListingStatus.PUBLISHED || property.listingStatus() == ListingStatus.APPROVED) {
            throw AppException.badRequest("Property is already verified");
        }
        if (mediaRepository.countImagesByPropertyId(propertyId) == 0) {
            throw AppException.badRequest("Upload at least one property image before submitting for review");
        }
        if (mediaRepository.countDocumentsByPropertyId(propertyId) == 0) {
            throw AppException.badRequest("Upload at least one supporting property document before submitting for review");
        }

        Instant now = Instant.now();
        propertyRepository.updateListingStatus(propertyId, ListingStatus.PENDING_REVIEW, now);
        verificationRepository.insert(new PropertyVerification(
                UUID.randomUUID(),
                propertyId,
                VerificationStatus.PENDING,
                null,
                null,
                false,
                null,
                now,
                now
        ));

        auditService.record(userId, "PROPERTY_SUBMITTED_FOR_VERIFICATION", "PROPERTY", propertyId, Map.of());
        return getOwnedPropertyDetail(userId, propertyId);
    }

    @Transactional
    public PropertyDetailView changeListingStatusBySeller(UUID userId, UUID propertyId, ListingStatus targetStatus) {
        PropertySummaryRow row = requireOwnedSummary(userId, propertyId);
        Property property = row.property();
        ListingStatus current = property.listingStatus();

        if (current == ListingStatus.SUSPENDED) {
            throw AppException.forbidden("Suspended listings can only be changed by an administrator");
        }

        Instant now = Instant.now();
        switch (targetStatus) {
            case PUBLISHED -> {
                if (agreementService != null) {
                    agreementService.requireCurrentAcceptance(
                            userId, "SELLER", "Please accept the BetNet Seller Commission Agreement before publishing a property.");
                }
                assertPublishEligible(row);
                propertyRepository.updateListingStatus(propertyId, ListingStatus.PUBLISHED, now);
            }
            case HIDDEN, UNAVAILABLE, SOLD -> {
                if (current != ListingStatus.APPROVED
                        && current != ListingStatus.PUBLISHED
                        && current != ListingStatus.HIDDEN
                        && current != ListingStatus.UNAVAILABLE) {
                    throw AppException.badRequest("Only verified listings can be marked hidden, unavailable, or sold");
                }
                propertyRepository.updateListingStatus(propertyId, targetStatus, now);
            }
            default -> throw AppException.forbidden("Sellers cannot directly set listing status to " + targetStatus);
        }

        auditService.record(userId, "PROPERTY_STATUS_CHANGED", "PROPERTY", propertyId,
                Map.of("newStatus", targetStatus.name()));
        return getOwnedPropertyDetail(userId, propertyId);
    }

    @Transactional
    public PropertyImageView uploadImage(UUID userId, UUID propertyId, MultipartFile file, boolean makePrimary) {
        requireOwnedSummary(userId, propertyId);
        int existingCount = mediaRepository.countImagesByPropertyId(propertyId);
        if (existingCount >= 12) {
            throw AppException.badRequest("A maximum of 12 images per property is allowed.", "file");
        }
        StoredFile stored = storageService.storePropertyImage(propertyId, file);
        boolean primary = makePrimary || existingCount == 0;
        if (primary) {
            mediaRepository.clearPrimaryImage(propertyId);
        }

        UUID imageId = UUID.randomUUID();
        PropertyImage image = new PropertyImage(
                imageId,
                propertyId,
                stored.sanitizedFilename(),
                stored.detectedContentType(),
                stored.fileSizeBytes(),
                stored.privateFileKey(),
                existingCount,
                primary,
                Instant.now()
        );
        mediaRepository.insertImage(image);
        auditService.record(userId, "PROPERTY_IMAGE_UPLOADED", "PROPERTY", propertyId,
                Map.of("imageId", imageId.toString()));
        return toImageView(image);
    }

    @Transactional
    public void deleteImage(UUID userId, UUID imageId) {
        PropertyImage image = mediaRepository.findImageById(imageId)
                .orElseThrow(() -> AppException.notFound("Property image not found"));
        requireOwnedSummary(userId, image.propertyId());

        mediaRepository.deleteImage(imageId);
        storageService.deleteIfExists(image.storageKey());

        if (image.primary()) {
            List<PropertyImage> remaining = mediaRepository.findImagesByPropertyId(image.propertyId());
            if (!remaining.isEmpty()) {
                PropertyImage first = remaining.getFirst();
                mediaRepository.updateImageOrderAndPrimary(first.id(), first.displayOrder(), true);
            }
        }
        auditService.record(userId, "PROPERTY_IMAGE_DELETED", "PROPERTY", image.propertyId(),
                Map.of("imageId", imageId.toString()));
    }

    @Transactional
    public List<PropertyImageView> reorderImages(UUID userId, ReorderImagesRequest request) {
        if (request.items().isEmpty()) {
            return List.of();
        }
        PropertyImage first = mediaRepository.findImageById(request.items().getFirst().imageId())
                .orElseThrow(() -> AppException.notFound("Property image not found"));
        UUID propertyId = first.propertyId();
        requireOwnedSummary(userId, propertyId);

        List<PropertyImage> ownedImages = mediaRepository.findImagesByPropertyId(propertyId);
        Set<UUID> ownedIds = ownedImages.stream().map(PropertyImage::id).collect(java.util.stream.Collectors.toSet());

        boolean hasPrimary = request.items().stream().anyMatch(ImageOrderItem::primary);
        mediaRepository.clearPrimaryImage(propertyId);

        for (int i = 0; i < request.items().size(); i++) {
            ImageOrderItem item = request.items().get(i);
            if (!ownedIds.contains(item.imageId())) {
                throw AppException.badRequest("All reordered images must belong to the same property");
            }
            boolean primary = item.primary() || (!hasPrimary && i == 0);
            mediaRepository.updateImageOrderAndPrimary(item.imageId(), item.displayOrder(), primary);
        }
        return mediaRepository.findImagesByPropertyId(propertyId).stream().map(this::toImageView).toList();
    }

    @Transactional
    public PropertyDocumentView uploadDocument(UUID userId, UUID propertyId, DocumentType documentType, MultipartFile file) {
        if (documentType == null) {
            throw AppException.badRequest("Document type is required", "documentType");
        }
        requireOwnedSummary(userId, propertyId);
        StoredFile stored = storageService.storePropertyDocument(propertyId, file);
        Instant now = Instant.now();
        PropertyDocument doc = new PropertyDocument(
                UUID.randomUUID(),
                propertyId,
                documentType,
                stored.sanitizedFilename(),
                stored.detectedContentType(),
                stored.fileSizeBytes(),
                stored.privateFileKey(),
                now,
                now
        );
        mediaRepository.insertDocument(doc);
        auditService.record(userId, "PROPERTY_DOCUMENT_UPLOADED", "PROPERTY_DOCUMENT", doc.id(),
                Map.of("propertyId", propertyId.toString(), "documentType", documentType.name()));
        return toDocumentView(doc);
    }

    public AuthorizedPropertyImage loadImageForView(UUID imageId,
                                                    UUID viewerUserId,
                                                    Set<AdminPermissionCode> permissions) {
        PropertyImage image = mediaRepository.findImageById(imageId)
                .orElseThrow(() -> AppException.notFound("Property image not found"));
        PropertySummaryRow summary = propertyRepository.findSummaryById(image.propertyId())
                .orElseThrow(() -> AppException.notFound("Property not found"));

        boolean isPublic = propertyRepository.findPublicSummaryById(image.propertyId()).isPresent();
        boolean isOwner = viewerUserId != null && summary.ownerUserId().equals(viewerUserId);
        boolean isReviewer = permissions != null && permissions.contains(AdminPermissionCode.REVIEW_PROPERTY);
        boolean isAssignedInspector = viewerUserId != null
                && inspectionRepository.isInspectorAssignedToProperty(viewerUserId, image.propertyId());

        if (!isPublic && !isOwner && !isReviewer && !isAssignedInspector) {
            throw AppException.forbidden("You are not authorized to view this property image");
        }
        return new AuthorizedPropertyImage(image, storageService.loadAsResource(image.storageKey()));
    }

    public AuthorizedPropertyDocument loadDocumentForDownload(UUID documentId,
                                                            UUID actorId,
                                                            Set<AdminPermissionCode> permissions) {
        PropertyDocument doc = mediaRepository.findDocumentById(documentId)
                .orElseThrow(() -> AppException.notFound("Property document not found"));
        PropertySummaryRow summary = propertyRepository.findSummaryById(doc.propertyId())
                .orElseThrow(() -> AppException.notFound("Property not found"));

        boolean isOwner = summary.ownerUserId().equals(actorId);
        boolean isReviewer = permissions != null && permissions.contains(AdminPermissionCode.REVIEW_PROPERTY);
        boolean isAssignedInspector = inspectionRepository.isInspectorAssignedToProperty(actorId, doc.propertyId());

        if (!isOwner && !isReviewer && !isAssignedInspector) {
            throw AppException.forbidden("You are not authorized to download private property documents");
        }
        return new AuthorizedPropertyDocument(doc, storageService.loadAsResource(doc.privateFileKey()));
    }

    public void assertPublishEligible(PropertySummaryRow row) {
        if (row.ownerAccountStatus() != AccountStatus.ACTIVE) {
            throw AppException.badRequest("Owner account must be active before publishing");
        }
        if (row.sellerVerificationStatus() != VerificationStatus.APPROVED) {
            throw AppException.badRequest("Seller verification must be approved before publishing properties");
        }
        if (row.latestVerificationStatus() != VerificationStatus.APPROVED) {
            throw AppException.badRequest("Property verification must be approved before publishing");
        }
        if (row.inspectionRequired() && !inspectionRepository.hasPassedInspection(row.property().id())) {
            throw AppException.badRequest("Required physical inspection must pass before publishing");
        }
        int publishedCount = propertyRepository.countPublishedBySeller(row.property().sellerId());
        SubscriptionEligibilityPort.EligibilityResult subCheck =
                subscriptionEligibility.checkPublishEligibility(row.property().sellerId(), publishedCount);
        if (!subCheck.eligible()) {
            throw AppException.badRequest(subCheck.reason());
        }
    }

    public PropertyCardView toCardView(PropertySummaryRow row, boolean favorited) {
        Property p = row.property();
        String sellerName = row.sellerDisplayName() != null && !row.sellerDisplayName().isBlank()
                ? row.sellerDisplayName()
                : row.ownerFullName();
        String imageUrl = row.primaryImageId() == null
                ? null
                : "/api/v1/properties/images/" + row.primaryImageId() + "/file";

        return new PropertyCardView(
                p.id(),
                p.sellerId(),
                row.ownerUserId(),
                sellerName,
                row.sellerVerificationStatus() == VerificationStatus.APPROVED,
                p.title(),
                p.propertyType(),
                p.listingType(),
                p.price(),
                p.currency(),
                p.bedrooms(),
                p.bathrooms(),
                p.areaSize(),
                p.areaUnit(),
                p.city(),
                p.subCity(),
                p.neighborhood(),
                p.latitude(),
                p.longitude(),
                p.listingStatus(),
                row.latestVerificationStatus(),
                row.inspectionRequired(),
                row.primaryImageId(),
                imageUrl,
                favorited,
                p.createdAt(),
                p.updatedAt()
        );
    }

    private PropertyDetailView assemblePrivateDetail(PropertySummaryRow row) {
        UUID propertyId = row.property().id();
        List<PropertyImageView> images = mediaRepository.findImagesByPropertyId(propertyId).stream()
                .map(this::toImageView)
                .toList();
        List<PropertyDocumentView> docs = mediaRepository.findDocumentsByPropertyId(propertyId).stream()
                .map(this::toDocumentView)
                .toList();
        List<PropertyVerificationView> history = verificationRepository.findHistoryByPropertyId(propertyId).stream()
                .map(this::toVerificationView)
                .toList();
        PropertyVerificationView latest = history.isEmpty() ? null : history.getFirst();
        return toDetailView(row, false, images, docs, latest, history);
    }

    private PropertyDetailView toDetailView(PropertySummaryRow row,
                                            boolean favorited,
                                            List<PropertyImageView> images,
                                            List<PropertyDocumentView> documents,
                                            PropertyVerificationView latestVerification,
                                            List<PropertyVerificationView> history) {
        Property p = row.property();
        return new PropertyDetailView(
                toCardView(row, favorited),
                p.description(),
                p.landSize(),
                p.buildingSize(),
                p.country(),
                p.region(),
                p.addressDetails(),
                p.latitude(),
                p.longitude(),
                p.videoUrl(),
                row.sellerType(),
                images,
                documents,
                latestVerification,
                history
        );
    }

    private PropertyImageView toImageView(PropertyImage img) {
        return new PropertyImageView(
                img.id(),
                img.propertyId(),
                img.originalFilename(),
                img.contentType(),
                img.fileSizeBytes(),
                img.displayOrder(),
                img.primary(),
                "/api/v1/properties/images/" + img.id() + "/file"
        );
    }

    private PropertyDocumentView toDocumentView(PropertyDocument doc) {
        return new PropertyDocumentView(
                doc.id(),
                doc.propertyId(),
                doc.documentType(),
                doc.originalFilename(),
                doc.contentType(),
                doc.fileSizeBytes(),
                doc.submittedAt()
        );
    }

    private PropertyVerificationView toVerificationView(PropertyVerification pv) {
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

    private SellerProfile requireSellerProfile(UUID userId) {
        return sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.badRequest("Complete seller onboarding before managing properties"));
    }

    private PropertySummaryRow requireOwnedSummary(UUID userId, UUID propertyId) {
        PropertySummaryRow row = propertyRepository.findSummaryById(propertyId)
                .orElseThrow(() -> AppException.notFound("Property not found"));
        if (!row.ownerUserId().equals(userId)) {
            throw AppException.forbidden("You do not own this property listing");
        }
        return row;
    }

    private Property buildProperty(UUID id,
                                   UUID sellerId,
                                   PropertyRequest request,
                                   ListingStatus status,
                                   Instant createdAt,
                                   Instant updatedAt) {
        if (request.listingType() != null && request.listingType() != ListingType.FOR_SALE) {
            throw AppException.badRequest("BetNet supports property sales only. Rental listings are not permitted.", "listingType");
        }
        String title = CredentialValidator.validatePropertyTitle(request.title());
        String description = CredentialValidator.validatePropertyDescription(request.description());
        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) <= 0
                || request.price().scale() > 2) {
            throw AppException.badRequest("Sale price must be a positive number with up to 2 decimal places.", "price");
        }
        if (request.areaSize() == null || request.areaSize().compareTo(BigDecimal.ZERO) <= 0
                || request.areaSize().compareTo(new BigDecimal("1000000")) > 0) {
            throw AppException.badRequest("Property area must be a positive number up to 1,000,000.", "areaSize");
        }
        if (request.bedrooms() != null && (request.bedrooms() < 0 || request.bedrooms() > 50)) {
            throw AppException.badRequest("Bedrooms must be between 0 and 50.", "bedrooms");
        }
        if (request.bathrooms() != null && (request.bathrooms() < 0 || request.bathrooms() > 50)) {
            throw AppException.badRequest("Bathrooms must be between 0 and 50.", "bathrooms");
        }
        String country = CredentialValidator.validateLocation(request.country(), "country", true);
        String region = CredentialValidator.validateLocation(request.region(), "region", true);
        String city = CredentialValidator.validateLocation(request.city(), "city", true);
        String subCity = CredentialValidator.validateLocation(request.subCity(), "subCity", false);
        String neighborhood = trimToNull(request.neighborhood());
        validateCoordinates(request);
        String currency = (request.currency() == null || request.currency().isBlank())
                ? appProperties.getDefaultCurrency().toUpperCase(Locale.ROOT)
                : request.currency().trim().toUpperCase(Locale.ROOT);
        return new Property(
                id,
                sellerId,
                title,
                description,
                request.propertyType(),
                ListingType.FOR_SALE,
                request.price(),
                currency,
                request.bedrooms(),
                request.bathrooms(),
                request.areaSize(),
                request.areaUnit().trim(),
                request.landSize(),
                request.buildingSize(),
                country,
                region,
                city,
                subCity,
                neighborhood,
                trimToNull(request.addressDetails()),
                request.latitude(),
                request.longitude(),
                trimToNull(request.videoUrl()),
                status,
                createdAt,
                updatedAt
        );
    }

    private boolean hasCriticalChanges(Property existing, PropertyRequest req) {
        return !Objects.equals(existing.propertyType(), req.propertyType())
                || !Objects.equals(existing.listingType(), req.listingType())
                || existing.price().compareTo(req.price()) != 0
                || existing.areaSize().compareTo(req.areaSize()) != 0
                || !Objects.equals(existing.city().trim().toLowerCase(Locale.ROOT), req.city().trim().toLowerCase(Locale.ROOT))
                || !Objects.equals(trimToNull(existing.addressDetails()), trimToNull(req.addressDetails()));
    }

    private void validateCoordinates(PropertyRequest req) {
        if ((req.latitude() == null) != (req.longitude() == null)) {
            throw AppException.badRequest("Both latitude and longitude must be provided together", "latitude");
        }
        if (req.latitude() == null) {
            return;
        }
        double lat = req.latitude().doubleValue();
        double lng = req.longitude().doubleValue();
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
            throw AppException.badRequest("Coordinates are out of valid WGS84 bounds", "latitude");
        }
        if (req.country() != null && "ethiopia".equalsIgnoreCase(req.country().trim())) {
            if (lat < 3.0 || lat > 15.5 || lng < 32.5 || lng > 48.5) {
                throw AppException.badRequest("Coordinates must be within Ethiopia", "latitude");
            }
        }
    }

    private String trimToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
