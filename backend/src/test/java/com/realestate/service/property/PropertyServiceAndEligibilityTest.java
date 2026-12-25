package com.realestate.service.property;

import com.realestate.config.AppProperties;
import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PropertyDtos.PropertyDetailView;
import com.realestate.presentation.dto.PropertyDtos.PropertyRequest;
import com.realestate.repository.property.FavoriteRepository;
import com.realestate.repository.property.PropertyInspectionRepository;
import com.realestate.repository.property.PropertyMediaRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.property.PropertyVerificationRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.seller.PrivateFileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PropertyServiceAndEligibilityTest {

    @TempDir
    Path tempDir;

    @Mock private PropertyRepository propertyRepository;
    @Mock private PropertyMediaRepository mediaRepository;
    @Mock private PropertyVerificationRepository verificationRepository;
    @Mock private PropertyInspectionRepository inspectionRepository;
    @Mock private SellerProfileRepository sellerProfileRepository;
    @Mock private UserRepository userRepository;
    @Mock private FavoriteRepository favoriteRepository;
    @Mock private AuditService auditService;

    private PrivateFileStorageService storageService;
    private SubscriptionEligibilityPort subscriptionEligibility;
    private AppProperties appProperties;
    private PropertyService propertyService;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.setDefaultCurrency("ETB");
        appProperties.getStorage().setPrivateDir(tempDir.toString());
        storageService = new PrivateFileStorageService(appProperties);
        subscriptionEligibility = (sellerId, count) -> SubscriptionEligibilityPort.EligibilityResult.allow();
        propertyService = new PropertyService(
                propertyRepository,
                mediaRepository,
                verificationRepository,
                inspectionRepository,
                sellerProfileRepository,
                userRepository,
                favoriteRepository,
                storageService,
                subscriptionEligibility,
                auditService,
                appProperties
        );
    }

    private PropertyRequest sampleRequest(BigDecimal price, String city) {
        return new PropertyRequest(
                "Modern Bole Residence",
                "Spacious residential house located near diplomatic district with verified deed.",
                PropertyType.HOUSE,
                ListingType.FOR_SALE,
                price,
                null,
                4,
                3,
                new BigDecimal("420.00"),
                "sqm",
                new BigDecimal("500.00"),
                new BigDecimal("350.00"),
                "Ethiopia",
                "Addis Ababa",
                city,
                "Bole",
                "Atlas",
                null,
                null,
                null,
                null
        );
    }

    private PropertySummaryRow summaryRow(UUID ownerId,
                                          UUID sellerId,
                                          UUID propertyId,
                                          ListingStatus listingStatus,
                                          VerificationStatus sellerVerification,
                                          VerificationStatus propertyVerification,
                                          boolean inspectionRequired) {
        Instant now = Instant.now();
        Property property = new Property(
                propertyId, sellerId, "Modern Bole Residence",
                "Spacious residential house located near diplomatic district with verified deed.",
                PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("12500000.00"), "ETB",
                4, 3, new BigDecimal("420.00"), "sqm", new BigDecimal("500.00"), new BigDecimal("350.00"),
                "Ethiopia", "Addis Ababa", "Addis Ababa", "Bole", "Atlas", null,
                null, null, null, listingStatus, now, now
        );
        return new PropertySummaryRow(
                property, ownerId, "Selam Realty", "Selamawit Bekele", SellerType.OWNER,
                sellerVerification, AccountStatus.ACTIVE, null, propertyVerification, inspectionRequired
        );
    }

    @Test
    void createDraftRequiresSellerOnboardingAndAppliesConfiguredDefaultCurrency() {
        UUID userId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        SellerProfile seller = new SellerProfile(
                sellerId, userId, SellerType.OWNER, "Selam Realty", null, null, null,
                VerificationStatus.NOT_SUBMITTED, null, null, null, Instant.now(), Instant.now());

        when(sellerProfileRepository.findByUserId(userId)).thenReturn(Optional.of(seller));
        when(propertyRepository.findSummaryById(any(UUID.class))).thenAnswer(inv -> {
            UUID propId = inv.getArgument(0);
            return Optional.of(summaryRow(userId, sellerId, propId, ListingStatus.DRAFT,
                    VerificationStatus.NOT_SUBMITTED, VerificationStatus.NOT_SUBMITTED, false));
        });
        when(mediaRepository.findImagesByPropertyId(any())).thenReturn(List.of());
        when(mediaRepository.findDocumentsByPropertyId(any())).thenReturn(List.of());
        when(verificationRepository.findHistoryByPropertyId(any())).thenReturn(List.of());

        PropertyDetailView detail = propertyService.createDraft(userId, sampleRequest(new BigDecimal("12500000.00"), "Addis Ababa"));

        ArgumentCaptor<Property> captor = ArgumentCaptor.forClass(Property.class);
        verify(propertyRepository).insert(captor.capture());
        assertThat(captor.getValue().currency()).isEqualTo("ETB");
        assertThat(captor.getValue().listingStatus()).isEqualTo(ListingStatus.DRAFT);
        assertThat(detail.summary().title()).isEqualTo("Modern Bole Residence");
    }

    @Test
    void updatingPriceOnPublishedPropertyResetsListingToDraftForReverification() {
        UUID ownerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();

        PropertySummaryRow existing = summaryRow(ownerId, sellerId, propertyId,
                ListingStatus.PUBLISHED, VerificationStatus.APPROVED, VerificationStatus.APPROVED, false);
        when(propertyRepository.findSummaryById(propertyId)).thenReturn(Optional.of(existing));
        when(mediaRepository.findImagesByPropertyId(propertyId)).thenReturn(List.of());
        when(mediaRepository.findDocumentsByPropertyId(propertyId)).thenReturn(List.of());
        when(verificationRepository.findHistoryByPropertyId(propertyId)).thenReturn(List.of());

        propertyService.updateProperty(ownerId, propertyId, sampleRequest(new BigDecimal("15000000.00"), "Addis Ababa"));

        ArgumentCaptor<Property> captor = ArgumentCaptor.forClass(Property.class);
        verify(propertyRepository).update(captor.capture());
        assertThat(captor.getValue().listingStatus()).isEqualTo(ListingStatus.DRAFT);
    }

    @Test
    void nonOwnerCannotAccessOrModifyAnotherSellersProperty() {
        UUID ownerId = UUID.randomUUID();
        UUID intruderId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        PropertySummaryRow existing = summaryRow(ownerId, UUID.randomUUID(), propertyId,
                ListingStatus.DRAFT, VerificationStatus.APPROVED, VerificationStatus.NOT_SUBMITTED, false);

        when(propertyRepository.findSummaryById(propertyId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> propertyService.getOwnedPropertyDetail(intruderId, propertyId))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void publishEnforcesSellerApprovalPropertyVerificationInspectionAndSubscriptionHook() {
        UUID ownerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();

        // 1. Unverified seller cannot publish
        PropertySummaryRow unverifiedSeller = summaryRow(ownerId, sellerId, propertyId,
                ListingStatus.APPROVED, VerificationStatus.PENDING, VerificationStatus.APPROVED, false);
        assertThatThrownBy(() -> propertyService.assertPublishEligible(unverifiedSeller))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Seller verification must be approved");

        // 2. Inspection required but not passed
        PropertySummaryRow pendingInspection = summaryRow(ownerId, sellerId, propertyId,
                ListingStatus.APPROVED, VerificationStatus.APPROVED, VerificationStatus.APPROVED, true);
        when(inspectionRepository.hasPassedInspection(propertyId)).thenReturn(false);
        assertThatThrownBy(() -> propertyService.assertPublishEligible(pendingInspection))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("physical inspection must pass");

        // 3. Subscription hook denies when plan quota exhausted
        SubscriptionEligibilityPort denyingHook = (sId, count) ->
                SubscriptionEligibilityPort.EligibilityResult.deny("Active subscription quota exceeded");
        PropertyService gatedService = new PropertyService(
                propertyRepository, mediaRepository, verificationRepository, inspectionRepository,
                sellerProfileRepository, userRepository, favoriteRepository, storageService,
                denyingHook, auditService, appProperties
        );
        PropertySummaryRow approvedReady = summaryRow(ownerId, sellerId, propertyId,
                ListingStatus.APPROVED, VerificationStatus.APPROVED, VerificationStatus.APPROVED, false);
        when(propertyRepository.countPublishedBySeller(sellerId)).thenReturn(3);
        assertThatThrownBy(() -> gatedService.assertPublishEligible(approvedReady))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("subscription quota exceeded");
    }

    @Test
    void publicPropertyDetailOmitsPrivateDocuments() {
        UUID ownerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        PropertySummaryRow row = summaryRow(ownerId, sellerId, propertyId,
                ListingStatus.PUBLISHED, VerificationStatus.APPROVED, VerificationStatus.APPROVED, false);

        when(propertyRepository.findPublicSummaryById(propertyId)).thenReturn(Optional.of(row));
        when(mediaRepository.findImagesByPropertyId(propertyId)).thenReturn(List.of());

        PropertyDetailView publicDetail = propertyService.getPublicPropertyDetail(propertyId, null);
        assertThat(publicDetail.documents()).isEmpty();
        assertThat(publicDetail.verificationHistory()).isEmpty();
    }
}
