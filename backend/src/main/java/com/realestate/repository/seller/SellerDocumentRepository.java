package com.realestate.repository.seller;

import com.realestate.domain.entity.SellerVerificationDocument;
import com.realestate.domain.enums.VerificationStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SellerDocumentRepository {

    void insert(SellerVerificationDocument doc);

    Optional<SellerVerificationDocument> findById(UUID id);

    List<SellerVerificationDocument> findBySellerId(UUID sellerId);

    long countBySellerId(UUID sellerId);

    int updateReviewDecision(UUID docId,
                             VerificationStatus status,
                             UUID reviewerId,
                             String rejectionReason,
                             Instant reviewedAt);

    int deleteByIdAndSellerId(UUID id, UUID sellerId);
}
