package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.Subscription;
import com.realestate.domain.entity.SubscriptionPlan;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.BillingInterval;
import com.realestate.domain.enums.SubscriptionStatus;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.subscription.SubscriptionPlanRepository;
import com.realestate.repository.subscription.SubscriptionRepository;
import com.realestate.repository.user.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreSubscriptionRepository implements SubscriptionRepository {

    private static final String COLLECTION = "subscriptions";
    private final Firestore firestore;
    private final SubscriptionPlanRepository planRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final UserRepository userRepository;

    public FirestoreSubscriptionRepository(Firestore firestore,
                                           SubscriptionPlanRepository planRepository,
                                           SellerProfileRepository sellerProfileRepository,
                                           UserRepository userRepository) {
        this.firestore = firestore;
        this.planRepository = planRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void insert(Subscription sub) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", sub.id().toString());
        data.put("sellerId", sub.sellerId().toString());
        data.put("planId", sub.planId().toString());
        data.put("subscriptionStatus", sub.subscriptionStatus().name());
        data.put("startDate", FirestoreSupport.toTimestamp(sub.startDate()));
        data.put("endDate", FirestoreSupport.toTimestamp(sub.endDate()));
        data.put("gracePeriodEnd", FirestoreSupport.toTimestamp(sub.gracePeriodEnd()));
        data.put("autoRenew", sub.autoRenew());
        data.put("createdAt", FirestoreSupport.toTimestamp(sub.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(sub.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(sub.id().toString()).set(data));
    }

    @Override
    public void updateState(UUID id,
                            SubscriptionStatus status,
                            Instant startDate,
                            Instant endDate,
                            Instant gracePeriodEnd,
                            boolean autoRenew,
                            Instant updatedAt) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("subscriptionStatus", status.name());
        updates.put("startDate", FirestoreSupport.toTimestamp(startDate));
        updates.put("endDate", FirestoreSupport.toTimestamp(endDate));
        updates.put("gracePeriodEnd", FirestoreSupport.toTimestamp(gracePeriodEnd));
        updates.put("autoRenew", autoRenew);
        updates.put("updatedAt", FirestoreSupport.toTimestamp(updatedAt));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).update(updates));
    }

    @Override
    public Optional<SubscriptionDetailRow> findById(UUID id) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).get());
        return doc.exists() ? Optional.of(toDetail(map(doc))) : Optional.empty();
    }

    @Override
    public Optional<SubscriptionDetailRow> findCurrentEffectiveBySellerId(UUID sellerId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString()))
                .stream()
                .map(this::map)
                .filter(s -> s.subscriptionStatus() == SubscriptionStatus.ACTIVE
                        || s.subscriptionStatus() == SubscriptionStatus.GRACE_PERIOD)
                .sorted(Comparator
                        .comparingInt((Subscription s) -> s.subscriptionStatus() == SubscriptionStatus.ACTIVE ? 0 : 1)
                        .thenComparing(Subscription::updatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Subscription::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .findFirst()
                .map(this::toDetail);
    }

    @Override
    public List<SubscriptionDetailRow> findHistoryBySellerId(UUID sellerId, int page, int size) {
        List<SubscriptionDetailRow> all = FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString()))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(Subscription::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toDetail)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countBySellerId(UUID sellerId) {
        return FirestoreSupport.await(
                firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString()).count().get()).getCount();
    }

    @Override
    public List<SubscriptionDetailRow> findAllForAdmin(SubscriptionStatus status, int page, int size) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("subscriptionStatus", status.name());
        }
        List<SubscriptionDetailRow> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(Subscription::updatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Subscription::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toDetail)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countAllForAdmin(SubscriptionStatus status) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("subscriptionStatus", status.name());
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    @Override
    public List<SubscriptionDetailRow> findActivePastEndDate(Instant now) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("subscriptionStatus", SubscriptionStatus.ACTIVE.name()))
                .stream()
                .map(this::map)
                .filter(s -> s.endDate() != null && s.endDate().isBefore(now))
                .map(this::toDetail)
                .toList();
    }

    @Override
    public List<SubscriptionDetailRow> findGracePastEnd(Instant now) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("subscriptionStatus", SubscriptionStatus.GRACE_PERIOD.name()))
                .stream()
                .map(this::map)
                .filter(s -> s.gracePeriodEnd() != null && s.gracePeriodEnd().isBefore(now))
                .map(this::toDetail)
                .toList();
    }

    @Override
    public void closeActiveAndGraceExcept(UUID sellerId, UUID keepSubscriptionId, SubscriptionStatus targetStatus, Instant now) {
        List<QueryDocumentSnapshot> docs = FirestoreSupport.fetchAll(
                firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString()));
        for (QueryDocumentSnapshot d : docs) {
            Subscription sub = map(d);
            if (!sub.id().equals(keepSubscriptionId)
                    && (sub.subscriptionStatus() == SubscriptionStatus.ACTIVE
                    || sub.subscriptionStatus() == SubscriptionStatus.GRACE_PERIOD)) {
                FirestoreSupport.await(d.getReference().update(
                        "subscriptionStatus", targetStatus.name(),
                        "updatedAt", FirestoreSupport.toTimestamp(now)));
            }
        }
    }

    private SubscriptionDetailRow toDetail(Subscription sub) {
        Optional<SubscriptionPlan> plan = planRepository.findById(sub.planId());
        Optional<SellerProfile> seller = sellerProfileRepository.findById(sub.sellerId());
        UUID ownerUserId = seller.map(SellerProfile::userId).orElse(null);
        String ownerFullName = ownerUserId == null ? "Unknown"
                : userRepository.findById(ownerUserId).map(User::fullName).orElse("Unknown");

        return new SubscriptionDetailRow(
                sub,
                plan.map(SubscriptionPlan::name).orElse("Plan"),
                plan.map(SubscriptionPlan::price).orElse(BigDecimal.ZERO),
                plan.map(SubscriptionPlan::currency).orElse("ETB"),
                plan.map(SubscriptionPlan::billingInterval).orElse(BillingInterval.MONTHLY),
                plan.map(SubscriptionPlan::maxActiveListings).orElse(1),
                seller.map(SellerProfile::displayName).orElse(null),
                ownerFullName,
                ownerUserId
        );
    }

    private Subscription map(DocumentSnapshot doc) {
        return new Subscription(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "sellerId"),
                FirestoreSupport.getUuid(doc, "planId"),
                SubscriptionStatus.valueOf(doc.getString("subscriptionStatus")),
                FirestoreSupport.getInstant(doc, "startDate"),
                FirestoreSupport.getInstant(doc, "endDate"),
                FirestoreSupport.getInstant(doc, "gracePeriodEnd"),
                FirestoreSupport.getBoolean(doc, "autoRenew", false),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
