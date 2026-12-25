package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.realestate.domain.entity.Appointment;
import com.realestate.domain.enums.AppointmentStatus;
import com.realestate.repository.engagement.AppointmentRepository;
import com.realestate.repository.engagement.InquiryConversationRepository;
import com.realestate.repository.engagement.InquiryConversationRepository.InquirySummaryRow;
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
public class FirestoreAppointmentRepository implements AppointmentRepository {

    private static final String COLLECTION = "appointments";
    private final Firestore firestore;
    private final InquiryConversationRepository inquiryRepository;

    public FirestoreAppointmentRepository(Firestore firestore, InquiryConversationRepository inquiryRepository) {
        this.firestore = firestore;
        this.inquiryRepository = inquiryRepository;
    }

    @Override
    public void insert(Appointment appt) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", appt.id().toString());
        data.put("inquiryId", appt.inquiryId().toString());
        data.put("requestedStartAt", FirestoreSupport.toTimestamp(appt.requestedStartAt()));
        data.put("requestedEndAt", FirestoreSupport.toTimestamp(appt.requestedEndAt()));
        data.put("appointmentStatus", appt.appointmentStatus().name());
        data.put("meetingLocation", appt.meetingLocation());
        data.put("sellerResponse", appt.sellerResponse());
        data.put("cancelledByUserId", FirestoreSupport.uuidToString(appt.cancelledByUserId()));
        data.put("createdAt", FirestoreSupport.toTimestamp(appt.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(appt.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(appt.id().toString()).set(data));
    }

    @Override
    public Optional<AppointmentSummaryRow> findById(UUID id) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).get());
        return doc.exists() ? Optional.of(toSummary(map(doc))) : Optional.empty();
    }

    @Override
    public List<AppointmentSummaryRow> findForUser(UUID userId, AppointmentStatus status, int page, int size) {
        return FirestoreSupport.paginate(filterForUser(userId, status), page, size);
    }

    @Override
    public long countForUser(UUID userId, AppointmentStatus status) {
        return filterForUser(userId, status).size();
    }

    @Override
    public List<AppointmentSummaryRow> findAllForAdmin(AppointmentStatus status, int page, int size) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("appointmentStatus", status.name());
        }
        List<AppointmentSummaryRow> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(Appointment::requestedStartAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countAllForAdmin(AppointmentStatus status) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("appointmentStatus", status.name());
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    @Override
    public void updateScheduleAndStatus(UUID id,
                                        Instant startAt,
                                        Instant endAt,
                                        AppointmentStatus status,
                                        String meetingLocation,
                                        String sellerResponse,
                                        UUID cancelledByUserId,
                                        Instant updatedAt) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("requestedStartAt", FirestoreSupport.toTimestamp(startAt));
        updates.put("requestedEndAt", FirestoreSupport.toTimestamp(endAt));
        updates.put("appointmentStatus", status.name());
        updates.put("meetingLocation", meetingLocation);
        updates.put("sellerResponse", sellerResponse);
        updates.put("cancelledByUserId", FirestoreSupport.uuidToString(cancelledByUserId));
        updates.put("updatedAt", FirestoreSupport.toTimestamp(updatedAt));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).update(updates));
    }

    private List<AppointmentSummaryRow> filterForUser(UUID userId, AppointmentStatus status) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("appointmentStatus", status.name());
        }
        return FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(Appointment::requestedStartAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .filter(row -> userId.equals(row.buyerId()) || userId.equals(row.sellerOwnerUserId()))
                .toList();
    }

    private AppointmentSummaryRow toSummary(Appointment appt) {
        Optional<InquirySummaryRow> inq = inquiryRepository.findInquiryById(appt.inquiryId());
        return new AppointmentSummaryRow(
                appt,
                inq.map(r -> r.inquiry().propertyId()).orElse(null),
                inq.map(InquirySummaryRow::propertyTitle).orElse("Property"),
                inq.map(InquirySummaryRow::propertyCity).orElse(""),
                inq.map(r -> r.inquiry().buyerId()).orElse(null),
                inq.map(InquirySummaryRow::buyerName).orElse("Buyer"),
                inq.map(InquirySummaryRow::sellerOwnerUserId).orElse(null),
                inq.map(InquirySummaryRow::sellerName).orElse("Seller")
        );
    }

    private Appointment map(DocumentSnapshot doc) {
        return new Appointment(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "inquiryId"),
                FirestoreSupport.getInstant(doc, "requestedStartAt"),
                FirestoreSupport.getInstant(doc, "requestedEndAt"),
                AppointmentStatus.valueOf(doc.getString("appointmentStatus")),
                doc.getString("meetingLocation"),
                doc.getString("sellerResponse"),
                FirestoreSupport.getUuid(doc, "cancelledByUserId"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
