package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.entity.SellerVerificationDocument;
import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.repository.seller.SellerDocumentRepository;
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
public class FirestoreSellerDocumentRepository implements SellerDocumentRepository {

    private static final String COLLECTION = "seller_verification_documents";
    private final Firestore firestore;

    public FirestoreSellerDocumentRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void insert(SellerVerificationDocument doc) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", doc.id().toString());
        data.put("sellerId", doc.sellerId().toString());
        data.put("documentType", doc.documentType().name());
        data.put("originalFilename", doc.originalFilename());
        data.put("contentType", doc.contentType());
        data.put("fileSizeBytes", doc.fileSizeBytes());
        data.put("privateFileKey", doc.privateFileKey());
        data.put("reviewStatus", doc.reviewStatus().name());
        data.put("reviewerId", FirestoreSupport.uuidToString(doc.reviewerId()));
        data.put("rejectionReason", doc.rejectionReason());
        data.put("submittedAt", FirestoreSupport.toTimestamp(doc.submittedAt()));
        data.put("reviewedAt", FirestoreSupport.toTimestamp(doc.reviewedAt()));
        data.put("createdAt", FirestoreSupport.toTimestamp(doc.createdAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(doc.id().toString()).set(data));
    }

    @Override
    public Optional<SellerVerificationDocument> findById(UUID id) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).get());
        return doc.exists() ? Optional.of(map(doc)) : Optional.empty();
    }

    @Override
    public List<SellerVerificationDocument> findBySellerId(UUID sellerId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString()))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(SellerVerificationDocument::submittedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public long countBySellerId(UUID sellerId) {
        return FirestoreSupport.await(
                firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString()).count().get()).getCount();
    }

    @Override
    public int updateReviewDecision(UUID docId,
                                    VerificationStatus status,
                                    UUID reviewerId,
                                    String rejectionReason,
                                    Instant reviewedAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(docId.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("reviewStatus", status.name());
        updates.put("reviewerId", FirestoreSupport.uuidToString(reviewerId));
        updates.put("rejectionReason", rejectionReason);
        updates.put("reviewedAt", FirestoreSupport.toTimestamp(reviewedAt));
        FirestoreSupport.await(ref.update(updates));
        return 1;
    }

    @Override
    public int deleteByIdAndSellerId(UUID id, UUID sellerId) {
        DocumentReference ref = firestore.collection(COLLECTION).document(id.toString());
        DocumentSnapshot snap = FirestoreSupport.await(ref.get());
        if (!snap.exists() || !sellerId.toString().equals(snap.getString("sellerId"))) {
            return 0;
        }
        FirestoreSupport.await(ref.delete());
        return 1;
    }

    private SellerVerificationDocument map(DocumentSnapshot doc) {
        return new SellerVerificationDocument(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "sellerId"),
                DocumentType.valueOf(doc.getString("documentType")),
                doc.getString("originalFilename"),
                doc.getString("contentType"),
                FirestoreSupport.getLong(doc, "fileSizeBytes", 0L),
                doc.getString("privateFileKey"),
                VerificationStatus.valueOf(doc.getString("reviewStatus")),
                FirestoreSupport.getUuid(doc, "reviewerId"),
                doc.getString("rejectionReason"),
                FirestoreSupport.getInstant(doc, "submittedAt"),
                FirestoreSupport.getInstant(doc, "reviewedAt"),
                FirestoreSupport.getInstant(doc, "createdAt")
        );
    }
}
