package com.realestate.service.property;

import com.realestate.domain.entity.Favorite;
import com.realestate.domain.entity.Property;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.repository.property.FavoriteRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock private FavoriteRepository favoriteRepository;
    @Mock private PropertyRepository propertyRepository;
    @Mock private PropertyService propertyService;

    private FavoriteService favoriteService;

    @BeforeEach
    void setUp() {
        favoriteService = new FavoriteService(favoriteRepository, propertyRepository, propertyService);
    }

    @Test
    void addFavoriteRejectsUnpublishedAndInsertsIdempotentlyForPublished() {
        UUID buyerId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();

        when(propertyRepository.findPublicSummaryById(propertyId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> favoriteService.addFavorite(buyerId, propertyId))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Published property");

        Instant now = Instant.now();
        Property prop = new Property(
                propertyId, UUID.randomUUID(), "Bole Residence", "Verified residence listing with private garage.",
                PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("8500000"), "ETB",
                3, 3, new BigDecimal("210"), "sqm", null, null,
                "Ethiopia", "Addis Ababa", "Addis Ababa", null, null, null, null, null, null,
                ListingStatus.PUBLISHED, now, now);
        PropertySummaryRow row = new PropertySummaryRow(
                prop, UUID.randomUUID(), "Seller", "Seller", SellerType.OWNER,
                VerificationStatus.APPROVED, AccountStatus.ACTIVE, null, VerificationStatus.APPROVED, false);

        when(propertyRepository.findPublicSummaryById(propertyId)).thenReturn(Optional.of(row));
        favoriteService.addFavorite(buyerId, propertyId);

        verify(favoriteRepository).insertIfAbsent(any(Favorite.class));
        favoriteService.removeFavorite(buyerId, propertyId);
        verify(favoriteRepository).delete(buyerId, propertyId);
    }
}
