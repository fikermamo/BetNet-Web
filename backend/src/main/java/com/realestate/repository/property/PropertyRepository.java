package com.realestate.repository.property;

import com.realestate.domain.entity.Property;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyRepository {

    record PropertySummaryRow(
            Property property,
            UUID ownerUserId,
            String sellerDisplayName,
            String ownerFullName,
            SellerType sellerType,
            VerificationStatus sellerVerificationStatus,
            AccountStatus ownerAccountStatus,
            UUID primaryImageId,
            VerificationStatus latestVerificationStatus,
            boolean inspectionRequired
    ) {
    }

    record SearchCriteria(
            String query,
            String city,
            PropertyType propertyType,
            ListingType listingType,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer minBedrooms,
            Integer minBathrooms,
            BigDecimal minArea,
            UUID sellerId,
            String sort
    ) {
    }

    void insert(Property property);

    int update(Property property);

    int updateListingStatus(UUID propertyId, ListingStatus status, Instant updatedAt);

    int deleteById(UUID propertyId);

    Optional<Property> findById(UUID propertyId);

    Optional<PropertySummaryRow> findSummaryById(UUID propertyId);

    Optional<PropertySummaryRow> findPublicSummaryById(UUID propertyId);

    List<PropertySummaryRow> findPublicListings(SearchCriteria criteria, int page, int size);

    List<PropertySummaryRow> findPublicStructuredMatches(SearchCriteria criteria);

    long countPublicListings(SearchCriteria criteria);

    List<PropertySummaryRow> findSellerListings(UUID sellerId, ListingStatus status, int page, int size);

    long countSellerListings(UUID sellerId, ListingStatus status);

    List<PropertySummaryRow> findAdminListings(String search,
                                               PropertyType propertyType,
                                               ListingStatus listingStatus,
                                               int page,
                                               int size);

    long countAdminListings(String search, PropertyType propertyType, ListingStatus listingStatus);

    List<PropertySummaryRow> findSimilarPublicProperties(UUID excludePropertyId,
                                                         PropertyType propertyType,
                                                         String city,
                                                         int limit);

    int countPublishedBySeller(UUID sellerId);

    int hideExcessPublishedListings(UUID sellerId, int keepCount, Instant now);
}
