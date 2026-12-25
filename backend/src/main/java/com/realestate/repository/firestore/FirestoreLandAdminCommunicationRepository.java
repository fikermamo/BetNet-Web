package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.entity.LandAdminCommunication;
import com.realestate.domain.entity.LandAdminCommunication.AttachmentMeta;
import com.realestate.domain.enums.CommunicationChannel;
import com.realestate.domain.enums.CommunicationDirection;
import com.realestate.domain.enums.CommunicationStatus;
import com.realestate.repository.landadmin.LandAdminCommunicationRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreLandAdminCommunicationRepository implements LandAdminCommunicationRepository {

    private static final String COLLECTION = "land_admin_communications";
    private final Firestore firestore;

    public FirestoreLandAdminCommunicationRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void insert(LandAdminCommunication c) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", c.id().toString());
        data.put("propertyVerificationId", c.propertyVerificationId().toString());
        data.put("propertyId", c.propertyId().toString());
        data.put("officeId", FirestoreSupport.uuidToString(c.officeId()));
        data.put("channel", c.channel().name());
        data.put("direction", c.direction().name());
        data.put("threadId", c.threadId());
        data.put("messageIdHeader", c.messageIdHeader());
        data.put("inReplyToHeader", c.inReplyToHeader());
        data.put("subject", c.subject());
        data.put("body", c.body());
        data.put("recipientEmail", c.recipientEmail());
        data.put("senderEmail", c.senderEmail());
        data.put("status", c.status().name());
        data.put("failureReason", c.failureReason());
        data.put("officialName", c.officialName());
        data.put("department", c.department());
        data.put("referenceNumber", c.referenceNumber());
        data.put("contactedAt", FirestoreSupport.toTimestamp(c.contactedAt()));
        data.put("adminId", FirestoreSupport.uuidToString(c.adminId()));
        data.put("adminConfirmed", c.adminConfirmed());
        data.put("attachments", serializeAttachments(c.attachments()));
        data.put("createdAt", FirestoreSupport.toTimestamp(c.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(c.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(c.id().toString()).set(data));
    }

    @Override
    public Optional<LandAdminCommunication> findById(UUID id) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).get());
        return doc.exists() ? Optional.of(map(doc)) : Optional.empty();
    }

    @Override
    public Optional<LandAdminCommunication> findByMessageIdHeader(String messageIdHeader) {
        if (messageIdHeader == null || messageIdHeader.isBlank()) {
            return Optional.empty();
        }
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("messageIdHeader", messageIdHeader.trim()).limit(1))
                .stream()
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<LandAdminCommunication> findByVerificationId(UUID verificationId,
                                                             String search,
                                                             CommunicationChannel channel,
                                                             CommunicationStatus status) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("propertyVerificationId", verificationId.toString()))
                .stream()
                .map(this::map)
                .filter(c -> channel == null || c.channel() == channel)
                .filter(c -> status == null || c.status() == status)
                .filter(c -> search == null || search.isBlank()
                        || FirestoreSupport.containsIgnoreCase(c.subject(), search)
                        || FirestoreSupport.containsIgnoreCase(c.body(), search)
                        || FirestoreSupport.containsIgnoreCase(c.officialName(), search)
                        || FirestoreSupport.containsIgnoreCase(c.referenceNumber(), search)
                        || FirestoreSupport.containsIgnoreCase(c.recipientEmail(), search)
                        || FirestoreSupport.containsIgnoreCase(c.senderEmail(), search))
                .sorted(Comparator.comparing(LandAdminCommunication::contactedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public List<LandAdminCommunication> findByThreadId(String threadId) {
        if (threadId == null || threadId.isBlank()) {
            return List.of();
        }
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("threadId", threadId))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(LandAdminCommunication::contactedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private List<Map<String, Object>> serializeAttachments(List<AttachmentMeta> list) {
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        List<Map<String, Object>> out = new ArrayList<>(list.size());
        for (AttachmentMeta a : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("storageKey", a.storageKey());
            m.put("originalFilename", a.originalFilename());
            m.put("contentType", a.contentType());
            m.put("fileSizeBytes", a.fileSizeBytes());
            m.put("sourcePropertyDocumentId", FirestoreSupport.uuidToString(a.sourcePropertyDocumentId()));
            out.add(m);
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private List<AttachmentMeta> deserializeAttachments(DocumentSnapshot doc) {
        Object raw = doc.get("attachments");
        if (!(raw instanceof List<?> items)) {
            return List.of();
        }
        List<AttachmentMeta> out = new ArrayList<>(items.size());
        for (Object item : items) {
            if (item instanceof Map<?, ?> m) {
                Object srcId = m.get("sourcePropertyDocumentId");
                Object sizeVal = m.get("fileSizeBytes");
                out.add(new AttachmentMeta(
                        (String) m.get("storageKey"),
                        (String) m.get("originalFilename"),
                        (String) m.get("contentType"),
                        sizeVal instanceof Number n ? n.longValue() : 0L,
                        srcId == null ? null : UUID.fromString(srcId.toString())
                ));
            }
        }
        return out;
    }

    private LandAdminCommunication map(DocumentSnapshot doc) {
        return new LandAdminCommunication(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "propertyVerificationId"),
                FirestoreSupport.getUuid(doc, "propertyId"),
                FirestoreSupport.getUuid(doc, "officeId"),
                CommunicationChannel.valueOf(doc.getString("channel")),
                CommunicationDirection.valueOf(doc.getString("direction")),
                doc.getString("threadId"),
                doc.getString("messageIdHeader"),
                doc.getString("inReplyToHeader"),
                doc.getString("subject"),
                doc.getString("body"),
                doc.getString("recipientEmail"),
                doc.getString("senderEmail"),
                CommunicationStatus.valueOf(doc.getString("status")),
                doc.getString("failureReason"),
                doc.getString("officialName"),
                doc.getString("department"),
                doc.getString("referenceNumber"),
                FirestoreSupport.getInstant(doc, "contactedAt"),
                FirestoreSupport.getUuid(doc, "adminId"),
                FirestoreSupport.getBoolean(doc, "adminConfirmed", false),
                deserializeAttachments(doc),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
