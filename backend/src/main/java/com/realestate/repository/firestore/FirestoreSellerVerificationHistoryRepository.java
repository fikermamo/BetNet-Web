package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.entity.SellerVerificationHistory;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.presentation.dto.SellerDtos.SellerVerificationHistoryView;
import com.realestate.repository.seller.SellerVerificationHistoryRepository;
import com.realestate.repository.user.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreSellerVerificationHistoryRepository implements SellerVerificationHistoryRepository {

    private static final String COLLECTION = "seller_verification_history";
    private final Firestore firestore;
    private final UserRepository userRepository;

    public FirestoreSellerVerificationHistoryRepository(Firestore firestore, UserRepository userRepository) {
        this.firestore = firestore;
        this.userRepository = userRepository;
    }

    @Override
    public void insert(SellerVerificationHistory entry) {
        String actorName = entry.actorId() == null
                ? "System"
                : userRepository.findById(entry.actorId()).map(User::fullName).orElse("System");
        Map<String, Object> data = new HashMap<>();
        data.put("id", entry.id().toString());
        data.put("sellerId", entry.sellerId().toString());
        data.put("previousStatus", entry.previousStatus() == null ? null : entry.previousStatus().name());
        data.put("newStatus", entry.newStatus().name());
        data.put("actorId", FirestoreSupport.uuidToString(entry.actorId()));
        data.put("actorName", actorName);
        data.put("notes", entry.notes());
        data.put("createdAt", FirestoreSupport.toTimestamp(entry.createdAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(entry.id().toString()).set(data));
    }

    @Override
    public List<SellerVerificationHistoryView> findBySellerId(UUID sellerId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString()))
                .stream()
                .map(this::mapView)
                .sorted(Comparator.comparing(SellerVerificationHistoryView::createdAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private SellerVerificationHistoryView mapView(DocumentSnapshot doc) {
        String prev = doc.getString("previousStatus");
        return new SellerVerificationHistoryView(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "sellerId"),
                prev == null ? null : VerificationStatus.valueOf(prev),
                VerificationStatus.valueOf(doc.getString("newStatus")),
                FirestoreSupport.getUuid(doc, "actorId"),
                doc.getString("actorName") != null ? doc.getString("actorName") : "System",
                doc.getString("notes"),
                FirestoreSupport.getInstant(doc, "createdAt")
        );
    }
}
