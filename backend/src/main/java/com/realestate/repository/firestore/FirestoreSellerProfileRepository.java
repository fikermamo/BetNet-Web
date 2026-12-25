package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.user.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreSellerProfileRepository implements SellerProfileRepository {

    static final String COLLECTION = "seller_profiles";
    private final Firestore firestore;
    private final UserRepository userRepository;

    public FirestoreSellerProfileRepository(Firestore firestore, UserRepository userRepository) {
        this.firestore = firestore;
        this.userRepository = userRepository;
    }

    @Override
    public void insert(SellerProfile profile) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", profile.id().toString());
        data.put("userId", profile.userId().toString());
        data.put("sellerType", profile.sellerType().name());
        data.put("displayName", profile.displayName());
        data.put("bio", profile.bio());
        data.put("businessRegistrationNumber", profile.businessRegistrationNumber());
        data.put("licenseNumber", profile.licenseNumber());
        data.put("verificationStatus", profile.verificationStatus().name());
        data.put("reviewNotes", profile.reviewNotes());
        data.put("reviewedBy", FirestoreSupport.uuidToString(profile.reviewedBy()));
        data.put("reviewedAt", FirestoreSupport.toTimestamp(profile.reviewedAt()));
        data.put("createdAt", FirestoreSupport.toTimestamp(profile.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(profile.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(profile.id().toString()).set(data));
    }

    @Override
    public Optional<SellerProfile> findById(UUID id) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).get());
        return doc.exists() ? Optional.of(map(doc)) : Optional.empty();
    }

    @Override
    public Optional<SellerAdminRow> findAdminRowById(UUID sellerId) {
        return findById(sellerId).map(this::toAdminRow);
    }

    @Override
    public Optional<SellerProfile> findByUserId(UUID userId) {
        List<QueryDocumentSnapshot> docs = FirestoreSupport.fetchAll(
                firestore.collection(COLLECTION).whereEqualTo("userId", userId.toString()).limit(1));
        return docs.stream().findFirst().map(this::map);
    }

    @Override
    public int updateDetails(SellerProfile profile) {
        DocumentReference ref = firestore.collection(COLLECTION).document(profile.id().toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("sellerType", profile.sellerType().name());
        updates.put("displayName", profile.displayName());
        updates.put("bio", profile.bio());
        updates.put("businessRegistrationNumber", profile.businessRegistrationNumber());
        updates.put("licenseNumber", profile.licenseNumber());
        updates.put("verificationStatus", profile.verificationStatus().name());
        updates.put("updatedAt", FirestoreSupport.toTimestamp(profile.updatedAt()));
        FirestoreSupport.await(ref.update(updates));
        return 1;
    }

    @Override
    public int updateVerificationDecision(UUID sellerId,
                                          VerificationStatus status,
                                          String reviewNotes,
                                          UUID reviewerId,
                                          Instant reviewedAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(sellerId.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("verificationStatus", status.name());
        updates.put("reviewNotes", reviewNotes);
        updates.put("reviewedBy", FirestoreSupport.uuidToString(reviewerId));
        updates.put("reviewedAt", FirestoreSupport.toTimestamp(reviewedAt));
        updates.put("updatedAt", FirestoreSupport.toTimestamp(reviewedAt));
        FirestoreSupport.await(ref.update(updates));
        return 1;
    }

    @Override
    public List<SellerAdminRow> findSellers(String search,
                                            VerificationStatus status,
                                            SellerType sellerType,
                                            int page,
                                            int size) {
        return FirestoreSupport.paginate(filterSellers(search, status, sellerType), page, size);
    }

    @Override
    public long countSellers(String search, VerificationStatus status, SellerType sellerType) {
        return filterSellers(search, status, sellerType).size();
    }

    private List<SellerAdminRow> filterSellers(String search, VerificationStatus status, SellerType sellerType) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("verificationStatus", status.name());
        }
        if (sellerType != null) {
            query = query.whereEqualTo("sellerType", sellerType.name());
        }
        return FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .map(this::toAdminRow)
                .filter(row -> search == null || search.isBlank()
                        || FirestoreSupport.containsIgnoreCase(row.profile().displayName(), search)
                        || FirestoreSupport.containsIgnoreCase(row.ownerFullName(), search)
                        || FirestoreSupport.containsIgnoreCase(row.ownerEmail(), search))
                .sorted(Comparator.comparing((SellerAdminRow r) -> r.profile().updatedAt(),
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private SellerAdminRow toAdminRow(SellerProfile profile) {
        Optional<User> owner = userRepository.findById(profile.userId());
        return new SellerAdminRow(
                profile,
                owner.map(User::fullName).orElse("Unknown"),
                owner.map(User::email).orElse(null),
                owner.map(User::phone).orElse(null),
                owner.map(User::accountStatus).orElse(AccountStatus.SUSPENDED)
        );
    }

    private SellerProfile map(DocumentSnapshot doc) {
        return new SellerProfile(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "userId"),
                SellerType.valueOf(doc.getString("sellerType")),
                doc.getString("displayName"),
                doc.getString("bio"),
                doc.getString("businessRegistrationNumber"),
                doc.getString("licenseNumber"),
                VerificationStatus.valueOf(doc.getString("verificationStatus")),
                doc.getString("reviewNotes"),
                FirestoreSupport.getUuid(doc, "reviewedBy"),
                FirestoreSupport.getInstant(doc, "reviewedAt"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
