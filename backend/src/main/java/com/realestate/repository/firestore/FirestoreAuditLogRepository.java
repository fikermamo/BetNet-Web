package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.realestate.domain.entity.AuditLogEntry;
import com.realestate.repository.audit.AuditLogRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreAuditLogRepository implements AuditLogRepository {

    private static final String COLLECTION = "audit_logs";
    private final Firestore firestore;

    public FirestoreAuditLogRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void insert(AuditLogEntry entry) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", entry.id().toString());
        data.put("actorId", FirestoreSupport.uuidToString(entry.actorId()));
        data.put("action", entry.action());
        data.put("entityType", entry.entityType());
        data.put("entityId", entry.entityId().toString());
        data.put("metadataJson", entry.metadataJson());
        data.put("createdAt", FirestoreSupport.toTimestamp(entry.createdAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(entry.id().toString()).set(data));
    }

    @Override
    public List<AuditLogEntry> findRecent(int page, int size) {
        List<QueryDocumentSnapshot> docs = FirestoreSupport.fetchAll(
                firestore.collection(COLLECTION)
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .offset(page * size)
                        .limit(size));
        return docs.stream().map(this::map).toList();
    }

    @Override
    public long countAll() {
        return FirestoreSupport.await(firestore.collection(COLLECTION).count().get()).getCount();
    }

    private AuditLogEntry map(DocumentSnapshot doc) {
        return new AuditLogEntry(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "actorId"),
                doc.getString("action"),
                doc.getString("entityType"),
                FirestoreSupport.getUuid(doc, "entityId"),
                doc.getString("metadataJson"),
                FirestoreSupport.getInstant(doc, "createdAt")
        );
    }
}
