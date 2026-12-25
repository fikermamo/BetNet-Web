package com.realestate.repository.property;

import com.realestate.domain.entity.PropertyVerification;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.VerificationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyVerificationRepository {

    record VerificationQueueRow(
            PropertyVerification verification,
            String propertyTitle,
            PropertyType propertyType,
            ListingType listingType,
            BigDecimal price,
            String currency,
            String city,
            String ownerFullName
    ) {
    }

    void insert(PropertyVerification v);

    Optional<PropertyVerification> findById(UUID verificationId);

    Optional<PropertyVerification> findLatestByPropertyId(UUID propertyId);

    List<PropertyVerification> findHistoryByPropertyId(UUID propertyId);

    int updateDecision(UUID verificationId,
                       VerificationStatus status,
                       UUID reviewerId,
                       String reviewNotes,
                       boolean inspectionRequired,
                       Instant approvedAt,
                       Instant updatedAt);

    List<VerificationQueueRow> findQueue(String search, VerificationStatus status, int page, int size);

    long countQueue(String search, VerificationStatus status);
}
