package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.PropertyVerification;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyVerificationRepository;
import com.realestate.repository.seller.SellerProfileRepository;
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
public class FirestorePropertyVerificationRepository implements PropertyVerificationRepository {

    static final String COLLECTION = "property_verifications";
    private final Firestore firestore;
    private final PropertyRepository propertyRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final UserRepository userRepository;

    public FirestorePropertyVerificationRepository(Firestore firestore,
                                                   PropertyRepository propertyRepository,
                                                   SellerProfileRepository sellerProfileRepository,
                                                   UserRepository userRepository) {
        this.firestore = firestore;
        this.propertyRepository = propertyRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void insert(PropertyVerification v) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", v.id().toString());
        data.put("propertyId", v.propertyId().toString());
        data.put("verificationStatus", v.verificationStatus().name());
        data.put("reviewerId", FirestoreSupport.uuidToString(v.reviewerId()));
        data.put("reviewNotes", v.reviewNotes());
        data.put("inspectionRequired", v.inspectionRequired());
        data.put("approvedAt", FirestoreSupport.toTimestamp(v.approvedAt()));
        data.put("createdAt", FirestoreSupport.toTimestamp(v.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(v.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(v.id().toString()).set(data));
    }

    @Override
    public Optional<PropertyVerification> findById(UUID verificationId) {
        DocumentSnapshot doc = FirestoreSupport.await(
                firestore.collection(COLLECTION).document(verificationId.toString()).get());
        return doc.exists() ? Optional.of(map(doc)) : Optional.empty();
    }

    @Override
    public Optional<PropertyVerification> findLatestByPropertyId(UUID propertyId) {
        return findHistoryByPropertyId(propertyId).stream().findFirst();
    }

    @Override
    public List<PropertyVerification> findHistoryByPropertyId(UUID propertyId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("propertyId", propertyId.toString()))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(PropertyVerification::updatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(PropertyVerification::createdAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(v -> v.id().toString(), Comparator.reverseOrder()))
                .toList();
    }

    @Override
    public int updateDecision(UUID verificationId,
                              VerificationStatus status,
                              UUID reviewerId,
                              String reviewNotes,
                              boolean inspectionRequired,
                              Instant approvedAt,
                              Instant updatedAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(verificationId.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("verificationStatus", status.name());
        updates.put("reviewerId", FirestoreSupport.uuidToString(reviewerId));
        updates.put("reviewNotes", reviewNotes);
        updates.put("inspectionRequired", inspectionRequired);
        updates.put("approvedAt", FirestoreSupport.toTimestamp(approvedAt));
        updates.put("updatedAt", FirestoreSupport.toTimestamp(updatedAt));
        FirestoreSupport.await(ref.update(updates));
        return 1;
    }

    @Override
    public List<VerificationQueueRow> findQueue(String search, VerificationStatus status, int page, int size) {
        return FirestoreSupport.paginate(filterQueue(search, status), page, size);
    }

    @Override
    public long countQueue(String search, VerificationStatus status) {
        return filterQueue(search, status).size();
    }

    private List<VerificationQueueRow> filterQueue(String search, VerificationStatus status) {
        Map<UUID, PropertyVerification> latestByProperty = new HashMap<>();
        for (DocumentSnapshot d : FirestoreSupport.fetchAll(firestore.collection(COLLECTION))) {
            PropertyVerification pv = map(d);
            latestByProperty.merge(pv.propertyId(), pv, (a, b) -> {
                int cmp = Comparator.comparing(PropertyVerification::updatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(PropertyVerification::createdAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .compare(a, b);
                return cmp >= 0 ? a : b;
            });
        }
        return latestByProperty.values().stream()
                .filter(pv -> status == null || pv.verificationStatus() == status)
                .sorted(Comparator.comparing(PropertyVerification::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toQueueRow)
                .filter(row -> search == null || search.isBlank()
                        || FirestoreSupport.containsIgnoreCase(row.propertyTitle(), search)
                        || FirestoreSupport.containsIgnoreCase(row.city(), search)
                        || FirestoreSupport.containsIgnoreCase(row.ownerFullName(), search))
                .toList();
    }

    private VerificationQueueRow toQueueRow(PropertyVerification pv) {
        Optional<Property> prop = propertyRepository.findById(pv.propertyId());
        String ownerName = prop.flatMap(p -> sellerProfileRepository.findById(p.sellerId()))
                .flatMap(sp -> userRepository.findById(sp.userId()))
                .map(User::fullName)
                .orElse("Unknown");
        return new VerificationQueueRow(
                pv,
                prop.map(Property::title).orElse("Property"),
                prop.map(Property::propertyType).orElse(PropertyType.HOUSE),
                prop.map(Property::listingType).orElse(ListingType.FOR_SALE),
                prop.map(Property::price).orElse(BigDecimal.ZERO),
                prop.map(Property::currency).orElse("ETB"),
                prop.map(Property::city).orElse(""),
                ownerName
        );
    }

    private PropertyVerification map(DocumentSnapshot doc) {
        return new PropertyVerification(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "propertyId"),
                VerificationStatus.valueOf(doc.getString("verificationStatus")),
                FirestoreSupport.getUuid(doc, "reviewerId"),
                doc.getString("reviewNotes"),
                FirestoreSupport.getBoolean(doc, "inspectionRequired", false),
                FirestoreSupport.getInstant(doc, "approvedAt"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
