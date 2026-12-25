package com.realestate.repository.subscription;

import com.realestate.domain.entity.Subscription;
import com.realestate.domain.enums.BillingInterval;
import com.realestate.domain.enums.SubscriptionStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository {

    record SubscriptionDetailRow(
            Subscription subscription,
            String planName,
            BigDecimal planPrice,
            String planCurrency,
            BillingInterval billingInterval,
            int maxActiveListings,
            String sellerDisplayName,
            String ownerFullName,
            UUID ownerUserId
    ) {
    }

    void insert(Subscription sub);

    void updateState(UUID id,
                     SubscriptionStatus status,
                     Instant startDate,
                     Instant endDate,
                     Instant gracePeriodEnd,
                     boolean autoRenew,
                     Instant updatedAt);

    Optional<SubscriptionDetailRow> findById(UUID id);

    Optional<SubscriptionDetailRow> findCurrentEffectiveBySellerId(UUID sellerId);

    List<SubscriptionDetailRow> findHistoryBySellerId(UUID sellerId, int page, int size);

    long countBySellerId(UUID sellerId);

    List<SubscriptionDetailRow> findAllForAdmin(SubscriptionStatus status, int page, int size);

    long countAllForAdmin(SubscriptionStatus status);

    List<SubscriptionDetailRow> findActivePastEndDate(Instant now);

    List<SubscriptionDetailRow> findGracePastEnd(Instant now);

    void closeActiveAndGraceExcept(UUID sellerId, UUID keepSubscriptionId, SubscriptionStatus targetStatus, Instant now);
}
