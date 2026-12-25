package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.realestate.domain.entity.LandAdminOffice;
import com.realestate.repository.landadmin.LandAdminOfficeRepository;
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
public class FirestoreLandAdminOfficeRepository implements LandAdminOfficeRepository {

    private static final String COLLECTION = "land_admin_offices";
    private final Firestore firestore;

    public FirestoreLandAdminOfficeRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void insert(LandAdminOffice office) {
        save(office);
    }

    @Override
    public void update(LandAdminOffice office) {
        save(office);
    }

    @Override
    public Optional<LandAdminOffice> findById(UUID id) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).get());
        return doc.exists() ? Optional.of(map(doc)) : Optional.empty();
    }

    @Override
    public List<LandAdminOffice> findAll(String search, boolean activeOnly) {
        Query query = firestore.collection(COLLECTION);
        if (activeOnly) {
            query = query.whereEqualTo("active", true);
        }
        return FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .filter(o -> search == null || search.isBlank()
                        || FirestoreSupport.containsIgnoreCase(o.officeName(), search)
                        || FirestoreSupport.containsIgnoreCase(o.city(), search)
                        || FirestoreSupport.containsIgnoreCase(o.subCity(), search)
                        || FirestoreSupport.containsIgnoreCase(o.region(), search)
                        || FirestoreSupport.containsIgnoreCase(o.department(), search))
                .sorted(Comparator.comparing(LandAdminOffice::officeName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private void save(LandAdminOffice o) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", o.id().toString());
        data.put("officeName", o.officeName());
        data.put("region", o.region());
        data.put("city", o.city());
        data.put("subCity", o.subCity());
        data.put("department", o.department());
        data.put("officialEmail", o.officialEmail());
        data.put("emailVerified", o.emailVerified());
        data.put("acceptsEmail", o.acceptsEmail());
        data.put("phone", o.phone());
        data.put("physicalAddress", o.physicalAddress());
        data.put("notes", o.notes());
        data.put("active", o.active());
        data.put("verifiedBy", FirestoreSupport.uuidToString(o.verifiedBy()));
        data.put("verifiedAt", FirestoreSupport.toTimestamp(o.verifiedAt()));
        data.put("createdAt", FirestoreSupport.toTimestamp(o.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(o.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(o.id().toString()).set(data));
    }

    private LandAdminOffice map(DocumentSnapshot doc) {
        return new LandAdminOffice(
                FirestoreSupport.getUuid(doc, "id"),
                doc.getString("officeName"),
                doc.getString("region"),
                doc.getString("city"),
                doc.getString("subCity"),
                doc.getString("department"),
                doc.getString("officialEmail"),
                FirestoreSupport.getBoolean(doc, "emailVerified", false),
                FirestoreSupport.getBoolean(doc, "acceptsEmail", false),
                doc.getString("phone"),
                doc.getString("physicalAddress"),
                doc.getString("notes"),
                FirestoreSupport.getBoolean(doc, "active", true),
                FirestoreSupport.getUuid(doc, "verifiedBy"),
                FirestoreSupport.getInstant(doc, "verifiedAt"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
