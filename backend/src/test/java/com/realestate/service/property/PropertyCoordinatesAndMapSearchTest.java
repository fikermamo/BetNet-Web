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
import com.realestate.presentation.dto.PropertyDtos.PropertyCardView;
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
import com.realestate.service.seller.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PropertyCoordinatesAndMapSearchTest {

    @Mock private PropertyRepository propertyRepository;
    @Mock private PropertyMediaRepository mediaRepository;
    @Mock private PropertyVerificationRepository verificationRepository;
    @Mock private PropertyInspectionRepository inspectionRepository;
    @Mock private SellerProfileRepository sellerProfileRepository;
    @Mock private UserRepository userRepository;
    @Mock private FavoriteRepository favoriteRepository;
    @Mock private FileStorageService storageService;
    @Mock private SubscriptionEligibilityPort subscriptionEligibility;
    @Mock private AuditService auditService;

    private PropertyService propertyService;

    @BeforeEach
    void setUp() {
        propertyService = new PropertyService(
                propertyRepository, mediaRepository, verificationRepository, inspectionRepository,
                sellerProfileRepository, userRepository, favoriteRepository, storageService,
                subscriptionEligibility, auditService, new AppProperties()
        );
    }

    @Test
    void rejectsHalfMissingOrNonEthiopianCoordinates() {
        UUID userId = UUID.randomUUID();
        SellerProfile seller = new SellerProfile(
                UUID.randomUUID(), userId, SellerType.OWNER, "Selam Homes", null, null, null,
                VerificationStatus.APPROVED, null, null, null, Instant.now(), Instant.now());
        when(sellerProfileRepository.findByUserId(userId)).thenReturn(Optional.of(seller));

        PropertyRequest missingLon = new PropertyRequest(
                "CMC Villa", "Modern family villa in CMC Addis Ababa with verified deed.",
                PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("12000000.00"), "ETB",
                4, 3, new BigDecimal("300"), "sqm", null, null,
                "Ethiopia", "Addis Ababa", "Addis Ababa", "Yeka", "CMC", null,
                new BigDecimal("9.0209"), null, null);

        assertThatThrownBy(() -> propertyService.createDraft(userId, missingLon))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("provided together");

        PropertyRequest outsideEthiopia = new PropertyRequest(
                "CMC Villa", "Modern family villa in CMC Addis Ababa with verified deed.",
                PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("12000000.00"), "ETB",
                4, 3, new BigDecimal("300"), "sqm", null, null,
                "Ethiopia", "Addis Ababa", "Addis Ababa", "Yeka", "CMC", null,
                new BigDecimal("48.8566"), new BigDecimal("2.3522"), null);

        assertThatThrownBy(() -> propertyService.createDraft(userId, outsideEthiopia))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("within Ethiopia");
    }

    @Test
    void propertyCardViewExposesActualCoordinatesWithoutRandomFallback() {
        UUID propertyId = UUID.randomUUID();
        Property propWithCoords = new Property(
                propertyId, UUID.randomUUID(), "CMC Residence", "Spacious villa in CMC.",
                PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("11500000"), "ETB",
                4, 3, new BigDecimal("280"), "sqm", null, null,
                "Ethiopia", "Addis Ababa", "Addis Ababa", "Yeka", "CMC", null,
                new BigDecimal("9.020900"), new BigDecimal("38.847300"), null,
                ListingStatus.PUBLISHED, Instant.now(), Instant.now());
        PropertySummaryRow row = new PropertySummaryRow(
                propWithCoords, UUID.randomUUID(), "Seller", "Owner", SellerType.OWNER,
                VerificationStatus.APPROVED, AccountStatus.ACTIVE, null, VerificationStatus.APPROVED, false);

        PropertyCardView card = propertyService.toCardView(row, false);
        assertThat(card.latitude()).isEqualByComparingTo(new BigDecimal("9.020900"));
        assertThat(card.longitude()).isEqualByComparingTo(new BigDecimal("38.847300"));
    }
}
