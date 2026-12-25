package com.realestate.repository.seller;

import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SellerProfileRepository {

    record SellerAdminRow(
            SellerProfile profile,
            String ownerFullName,
            String ownerEmail,
            String ownerPhone,
            AccountStatus ownerAccountStatus
    ) {
    }

    void insert(SellerProfile profile);

    Optional<SellerProfile> findById(UUID id);

    Optional<SellerAdminRow> findAdminRowById(UUID sellerId);

    Optional<SellerProfile> findByUserId(UUID userId);

    int updateDetails(SellerProfile profile);

    int updateVerificationDecision(UUID sellerId,
                                   VerificationStatus status,
                                   String reviewNotes,
                                   UUID reviewerId,
                                   Instant reviewedAt);

    List<SellerAdminRow> findSellers(String search,
                                     VerificationStatus status,
                                     SellerType sellerType,
                                     int page,
                                     int size);

    long countSellers(String search, VerificationStatus status, SellerType sellerType);
}
