package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.entity.SubscriptionPlan;
import com.realestate.domain.enums.BillingInterval;
import com.realestate.repository.subscription.SubscriptionPlanRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreSubscriptionPlanRepository implements SubscriptionPlanRepository {

    private static final String COLLECTION = "subscription_plans";
    private final Firestore firestore;

    public FirestoreSubscriptionPlanRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public List<SubscriptionPlan> findAllActive() {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("active", true))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(SubscriptionPlan::price)
                        .thenComparingInt(SubscriptionPlan::maxActiveListings))
                .toList();
    }

    @Override
    public List<SubscriptionPlan> findAll() {
        return FirestoreSupport.fetchAll(firestore.collection(COLLECTION))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(SubscriptionPlan::price)
                        .thenComparing(SubscriptionPlan::createdAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Override
    public Optional<SubscriptionPlan> findById(UUID id) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).get());
        return doc.exists() ? Optional.of(map(doc)) : Optional.empty();
    }

    @Override
    public Optional<SubscriptionPlan> findDefaultFreePlan() {
        return findAllActive().stream()
                .filter(p -> p.price().compareTo(BigDecimal.ZERO) == 0)
                .min(Comparator.comparingInt(SubscriptionPlan::maxActiveListings)
                        .thenComparing(SubscriptionPlan::createdAt, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    @Override
    public void insert(SubscriptionPlan plan) {
        save(plan);
    }

    @Override
    public void update(SubscriptionPlan plan) {
        save(plan);
    }

    private void save(SubscriptionPlan plan) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", plan.id().toString());
        data.put("name", plan.name());
        data.put("description", plan.description());
        data.put("price", FirestoreSupport.decimalToString(plan.price()));
        data.put("priceNum", FirestoreSupport.decimalToDouble(plan.price()));
        data.put("currency", plan.currency());
        data.put("billingInterval", plan.billingInterval().name());
        data.put("maxActiveListings", plan.maxActiveListings());
        data.put("featuresJson", plan.featuresJson());
        data.put("active", plan.active());
        data.put("createdAt", FirestoreSupport.toTimestamp(plan.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(plan.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(plan.id().toString()).set(data));
    }

    private SubscriptionPlan map(DocumentSnapshot doc) {
        return new SubscriptionPlan(
                FirestoreSupport.getUuid(doc, "id"),
                doc.getString("name"),
                doc.getString("description"),
                FirestoreSupport.getBigDecimal(doc, "price"),
                doc.getString("currency"),
                BillingInterval.valueOf(doc.getString("billingInterval")),
                FirestoreSupport.getInt(doc, "maxActiveListings", 1),
                doc.getString("featuresJson"),
                FirestoreSupport.getBoolean(doc, "active", true),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
