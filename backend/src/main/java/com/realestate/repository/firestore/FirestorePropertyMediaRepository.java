package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.realestate.domain.entity.PropertyDocument;
import com.realestate.domain.entity.PropertyImage;
import com.realestate.domain.enums.DocumentType;
import com.realestate.repository.property.PropertyMediaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestorePropertyMediaRepository implements PropertyMediaRepository {

    static final String IMAGES = "property_images";
    static final String DOCUMENTS = "property_documents";
    private final Firestore firestore;

    public FirestorePropertyMediaRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void insertImage(PropertyImage image) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", image.id().toString());
        data.put("propertyId", image.propertyId().toString());
        data.put("originalFilename", image.originalFilename());
        data.put("contentType", image.contentType());
        data.put("fileSizeBytes", image.fileSizeBytes());
        data.put("storageKey", image.storageKey());
        data.put("displayOrder", image.displayOrder());
        data.put("primary", image.primary());
        data.put("createdAt", FirestoreSupport.toTimestamp(image.createdAt()));
        FirestoreSupport.await(firestore.collection(IMAGES).document(image.id().toString()).set(data));
    }

    @Override
    public Optional<PropertyImage> findImageById(UUID imageId) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(IMAGES).document(imageId.toString()).get());
        return doc.exists() ? Optional.of(mapImage(doc)) : Optional.empty();
    }

    @Override
    public List<PropertyImage> findImagesByPropertyId(UUID propertyId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(IMAGES).whereEqualTo("propertyId", propertyId.toString()))
                .stream()
                .map(this::mapImage)
                .sorted(Comparator.comparing(PropertyImage::primary).reversed()
                        .thenComparingInt(PropertyImage::displayOrder)
                        .thenComparing(PropertyImage::createdAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Override
    public int countImagesByPropertyId(UUID propertyId) {
        return (int) FirestoreSupport.await(
                firestore.collection(IMAGES).whereEqualTo("propertyId", propertyId.toString()).count().get()).getCount();
    }

    @Override
    public void clearPrimaryImage(UUID propertyId) {
        List<QueryDocumentSnapshot> docs = FirestoreSupport.fetchAll(
                firestore.collection(IMAGES).whereEqualTo("propertyId", propertyId.toString()));
        for (QueryDocumentSnapshot d : docs) {
            if (FirestoreSupport.getBoolean(d, "primary", false)) {
                FirestoreSupport.await(d.getReference().update("primary", false));
            }
        }
    }

    @Override
    public int updateImageOrderAndPrimary(UUID imageId, int displayOrder, boolean primary) {
        DocumentReference ref = firestore.collection(IMAGES).document(imageId.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        FirestoreSupport.await(ref.update("displayOrder", displayOrder, "primary", primary));
        return 1;
    }

    @Override
    public int deleteImage(UUID imageId) {
        DocumentReference ref = firestore.collection(IMAGES).document(imageId.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        FirestoreSupport.await(ref.delete());
        return 1;
    }

    @Override
    public void insertDocument(PropertyDocument doc) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", doc.id().toString());
        data.put("propertyId", doc.propertyId().toString());
        data.put("documentType", doc.documentType().name());
        data.put("originalFilename", doc.originalFilename());
        data.put("contentType", doc.contentType());
        data.put("fileSizeBytes", doc.fileSizeBytes());
        data.put("privateFileKey", doc.privateFileKey());
        data.put("submittedAt", FirestoreSupport.toTimestamp(doc.submittedAt()));
        data.put("createdAt", FirestoreSupport.toTimestamp(doc.createdAt()));
        FirestoreSupport.await(firestore.collection(DOCUMENTS).document(doc.id().toString()).set(data));
    }

    @Override
    public Optional<PropertyDocument> findDocumentById(UUID docId) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(DOCUMENTS).document(docId.toString()).get());
        return doc.exists() ? Optional.of(mapDocument(doc)) : Optional.empty();
    }

    @Override
    public List<PropertyDocument> findDocumentsByPropertyId(UUID propertyId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(DOCUMENTS).whereEqualTo("propertyId", propertyId.toString()))
                .stream()
                .map(this::mapDocument)
                .sorted(Comparator.comparing(PropertyDocument::submittedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public long countDocumentsByPropertyId(UUID propertyId) {
        return FirestoreSupport.await(
                firestore.collection(DOCUMENTS).whereEqualTo("propertyId", propertyId.toString()).count().get()).getCount();
    }

    private PropertyImage mapImage(DocumentSnapshot doc) {
        return new PropertyImage(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "propertyId"),
                doc.getString("originalFilename"),
                doc.getString("contentType"),
                FirestoreSupport.getLong(doc, "fileSizeBytes", 0L),
                doc.getString("storageKey"),
                FirestoreSupport.getInt(doc, "displayOrder", 0),
                FirestoreSupport.getBoolean(doc, "primary", false),
                FirestoreSupport.getInstant(doc, "createdAt")
        );
    }

    private PropertyDocument mapDocument(DocumentSnapshot doc) {
        return new PropertyDocument(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "propertyId"),
                DocumentType.valueOf(doc.getString("documentType")),
                doc.getString("originalFilename"),
                doc.getString("contentType"),
                FirestoreSupport.getLong(doc, "fileSizeBytes", 0L),
                doc.getString("privateFileKey"),
                FirestoreSupport.getInstant(doc, "submittedAt"),
                FirestoreSupport.getInstant(doc, "createdAt")
        );
    }
}
