package com.realestate.domain.entity;

import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Property(
        UUID id,
        UUID sellerId,
        String title,
        String description,
        PropertyType propertyType,
        ListingType listingType,
        BigDecimal price,
        String currency,
        Integer bedrooms,
        Integer bathrooms,
        BigDecimal areaSize,
        String areaUnit,
        BigDecimal landSize,
        BigDecimal buildingSize,
        String country,
        String region,
        String city,
        String subCity,
        String neighborhood,
        String addressDetails,
        BigDecimal latitude,
        BigDecimal longitude,
        String videoUrl,
        ListingStatus listingStatus,
        Instant createdAt,
        Instant updatedAt
) {
}
