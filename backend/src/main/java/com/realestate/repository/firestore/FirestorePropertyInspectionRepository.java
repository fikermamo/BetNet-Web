package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.PropertyInspection;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.InspectionResult;
import com.realestate.repository.property.PropertyInspectionRepository;
import com.realestate.repository.property.PropertyRepository;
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
public class FirestorePropertyInspectionRepository implements PropertyInspectionRepository {

    static final String COLLECTION = "property_inspections";
    private final Firestore firestore;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;

    public FirestorePropertyInspectionRepository(Firestore firestore,
                                                 PropertyRepository propertyRepository,
                                                 UserRepository userRepository) {
        this.firestore = firestore;
        this.propertyRepository = propertyRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void insert(PropertyInspection inspection) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", inspection.id().toString());
        data.put("propertyId", inspection.propertyId().toString());
        data.put("inspectorId", inspection.inspectorId().toString());
        data.put("scheduledAt", FirestoreSupport.toTimestamp(inspection.scheduledAt()));
        data.put("inspectionDate", FirestoreSupport.toTimestamp(inspection.inspectionDate()));
        data.put("inspectionResult", inspection.inspectionResult().name());
        data.put("findings", inspection.findings());
        data.put("evidenceFileKeysJson", inspection.evidenceFileKeysJson());
        data.put("createdAt", FirestoreSupport.toTimestamp(inspection.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(inspection.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(inspection.id().toString()).set(data));
    }

    @Override
    public Optional<InspectionSummaryRow> findSummaryById(UUID inspectionId) {
        DocumentSnapshot doc = FirestoreSupport.await(
                firestore.collection(COLLECTION).document(inspectionId.toString()).get());
        return doc.exists() ? Optional.of(toSummary(map(doc))) : Optional.empty();
    }

    @Override
    public List<InspectionSummaryRow> findByPropertyId(UUID propertyId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("propertyId", propertyId.toString()))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(PropertyInspection::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .toList();
    }

    @Override
    public List<InspectionSummaryRow> findByInspectorId(UUID inspectorId, InspectionResult result, int page, int size) {
        Query query = firestore.collection(COLLECTION).whereEqualTo("inspectorId", inspectorId.toString());
        if (result != null) {
            query = query.whereEqualTo("inspectionResult", result.name());
        }
        List<InspectionSummaryRow> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(PropertyInspection::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countByInspectorId(UUID inspectorId, InspectionResult result) {
        Query query = firestore.collection(COLLECTION).whereEqualTo("inspectorId", inspectorId.toString());
        if (result != null) {
            query = query.whereEqualTo("inspectionResult", result.name());
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    @Override
    public List<InspectionSummaryRow> findAllForAdmin(InspectionResult result, int page, int size) {
        Query query = firestore.collection(COLLECTION);
        if (result != null) {
            query = query.whereEqualTo("inspectionResult", result.name());
        }
        List<InspectionSummaryRow> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(PropertyInspection::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countAllForAdmin(InspectionResult result) {
        Query query = firestore.collection(COLLECTION);
        if (result != null) {
            query = query.whereEqualTo("inspectionResult", result.name());
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    @Override
    public int updateSchedule(UUID inspectionId, Instant scheduledAt, Instant updatedAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(inspectionId.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        FirestoreSupport.await(ref.update(
                "scheduledAt", FirestoreSupport.toTimestamp(scheduledAt),
                "inspectionResult", InspectionResult.SCHEDULED.name(),
                "updatedAt", FirestoreSupport.toTimestamp(updatedAt)));
        return 1;
    }

    @Override
    public int submitReport(UUID inspectionId,
                            Instant inspectionDate,
                            InspectionResult result,
                            String findings,
                            String evidenceFileKeysJson,
                            Instant updatedAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(inspectionId.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("inspectionDate", FirestoreSupport.toTimestamp(inspectionDate));
        updates.put("inspectionResult", result.name());
        updates.put("findings", findings);
        updates.put("evidenceFileKeysJson", evidenceFileKeysJson);
        updates.put("updatedAt", FirestoreSupport.toTimestamp(updatedAt));
        FirestoreSupport.await(ref.update(updates));
        return 1;
    }

    @Override
    public boolean hasPassedInspection(UUID propertyId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("propertyId", propertyId.toString()))
                .stream()
                .map(this::map)
                .anyMatch(i -> i.inspectionResult() == InspectionResult.PASSED
                        || i.inspectionResult() == InspectionResult.COMPLETED);
    }

    @Override
    public boolean isInspectorAssignedToProperty(UUID inspectorId, UUID propertyId) {
        return !FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION)
                                .whereEqualTo("inspectorId", inspectorId.toString())
                                .whereEqualTo("propertyId", propertyId.toString())
                                .limit(1))
                .isEmpty();
    }

    private InspectionSummaryRow toSummary(PropertyInspection inspection) {
        Optional<Property> prop = propertyRepository.findById(inspection.propertyId());
        Optional<User> inspector = userRepository.findById(inspection.inspectorId());
        return new InspectionSummaryRow(
                inspection,
                prop.map(Property::title).orElse("Property"),
                prop.map(Property::city).orElse(""),
                inspector.map(User::fullName).orElse("Inspector"),
                inspector.map(User::email).orElse(null)
        );
    }

    private PropertyInspection map(DocumentSnapshot doc) {
        return new PropertyInspection(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "propertyId"),
                FirestoreSupport.getUuid(doc, "inspectorId"),
                FirestoreSupport.getInstant(doc, "scheduledAt"),
                FirestoreSupport.getInstant(doc, "inspectionDate"),
                InspectionResult.valueOf(doc.getString("inspectionResult")),
                doc.getString("findings"),
                doc.getString("evidenceFileKeysJson"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
