package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.realestate.domain.entity.ContactMessage;
import com.realestate.repository.engagement.ContactMessageRepository;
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
public class FirestoreContactMessageRepository implements ContactMessageRepository {

    private static final String COLLECTION = "contactMessages";
    private final Firestore firestore;

    public FirestoreContactMessageRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void insert(ContactMessage message) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", message.id().toString());
        data.put("userId", FirestoreSupport.uuidToString(message.userId()));
        data.put("name", message.name());
        data.put("email", message.email());
        data.put("subject", message.subject());
        data.put("message", message.message());
        data.put("status", message.status());
        data.put("adminNote", message.adminNote());
        data.put("reviewedBy", FirestoreSupport.uuidToString(message.reviewedBy()));
        data.put("createdAt", FirestoreSupport.toTimestamp(message.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(message.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(message.id().toString()).set(data));
    }

    @Override
    public Optional<ContactMessage> findById(UUID id) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).get());
        return doc.exists() ? Optional.of(map(doc)) : Optional.empty();
    }

    @Override
    public List<ContactMessage> findAll(String status, int page, int size) {
        Query query = firestore.collection(COLLECTION);
        if (status != null && !status.isBlank()) {
            query = query.whereEqualTo("status", status);
        }
        List<ContactMessage> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(ContactMessage::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countAll(String status) {
        Query query = firestore.collection(COLLECTION);
        if (status != null && !status.isBlank()) {
            query = query.whereEqualTo("status", status);
        }
        return FirestoreSupport.fetchAll(query).size();
    }

    @Override
    public void updateStatus(UUID id, String status, String adminNote, UUID reviewedBy, Instant updatedAt) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status);
        updates.put("adminNote", adminNote);
        updates.put("reviewedBy", FirestoreSupport.uuidToString(reviewedBy));
        updates.put("updatedAt", FirestoreSupport.toTimestamp(updatedAt));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).update(updates));
    }

    private ContactMessage map(DocumentSnapshot doc) {
        return new ContactMessage(
                UUID.fromString(doc.getId()),
                FirestoreSupport.getUuid(doc, "userId"),
                doc.getString("name"),
                doc.getString("email"),
                doc.getString("subject"),
                doc.getString("message"),
                doc.getString("status"),
                doc.getString("adminNote"),
                FirestoreSupport.getUuid(doc, "reviewedBy"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
