package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.Report;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.ReportStatus;
import com.realestate.repository.moderation.ReportRepository;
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
public class FirestoreReportRepository implements ReportRepository {

    private static final String COLLECTION = "reports";
    private final Firestore firestore;
    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;

    public FirestoreReportRepository(Firestore firestore,
                                     UserRepository userRepository,
                                     PropertyRepository propertyRepository) {
        this.firestore = firestore;
        this.userRepository = userRepository;
        this.propertyRepository = propertyRepository;
    }

    @Override
    public void insert(Report report) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", report.id().toString());
        data.put("reporterId", report.reporterId().toString());
        data.put("propertyId", FirestoreSupport.uuidToString(report.propertyId()));
        data.put("reportedUserId", FirestoreSupport.uuidToString(report.reportedUserId()));
        data.put("reason", report.reason());
        data.put("description", report.description());
        data.put("reportStatus", report.reportStatus().name());
        data.put("resolution", report.resolution());
        data.put("reviewerId", FirestoreSupport.uuidToString(report.reviewerId()));
        data.put("createdAt", FirestoreSupport.toTimestamp(report.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(report.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(report.id().toString()).set(data));
    }

    @Override
    public Optional<ReportSummaryRow> findById(UUID reportId) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(reportId.toString()).get());
        return doc.exists() ? Optional.of(toSummary(map(doc))) : Optional.empty();
    }

    @Override
    public List<ReportSummaryRow> findAllForAdmin(ReportStatus status, int page, int size) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("reportStatus", status.name());
        }
        List<ReportSummaryRow> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(Report::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countAllForAdmin(ReportStatus status) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("reportStatus", status.name());
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    @Override
    public void updateResolution(UUID reportId,
                                 ReportStatus status,
                                 String resolution,
                                 UUID reviewerId,
                                 Instant updatedAt) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("reportStatus", status.name());
        updates.put("resolution", resolution);
        updates.put("reviewerId", reviewerId.toString());
        updates.put("updatedAt", FirestoreSupport.toTimestamp(updatedAt));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(reportId.toString()).update(updates));
    }

    private ReportSummaryRow toSummary(Report report) {
        String reporterName = userRepository.findById(report.reporterId()).map(User::fullName).orElse("Unknown");
        String propertyTitle = report.propertyId() == null ? null
                : propertyRepository.findById(report.propertyId()).map(Property::title).orElse(null);
        String reportedUserName = report.reportedUserId() == null ? null
                : userRepository.findById(report.reportedUserId()).map(User::fullName).orElse(null);
        return new ReportSummaryRow(report, reporterName, propertyTitle, reportedUserName);
    }

    private Report map(DocumentSnapshot doc) {
        return new Report(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "reporterId"),
                FirestoreSupport.getUuid(doc, "propertyId"),
                FirestoreSupport.getUuid(doc, "reportedUserId"),
                doc.getString("reason"),
                doc.getString("description"),
                ReportStatus.valueOf(doc.getString("reportStatus")),
                doc.getString("resolution"),
                FirestoreSupport.getUuid(doc, "reviewerId"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
