package com.realestate.repository.engagement;

import com.realestate.domain.entity.Appointment;
import com.realestate.domain.enums.AppointmentStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository {

    record AppointmentSummaryRow(
            Appointment appointment,
            UUID propertyId,
            String propertyTitle,
            String propertyCity,
            UUID buyerId,
            String buyerName,
            UUID sellerOwnerUserId,
            String sellerName
    ) {
    }

    void insert(Appointment appt);

    Optional<AppointmentSummaryRow> findById(UUID id);

    List<AppointmentSummaryRow> findForUser(UUID userId, AppointmentStatus status, int page, int size);

    long countForUser(UUID userId, AppointmentStatus status);

    List<AppointmentSummaryRow> findAllForAdmin(AppointmentStatus status, int page, int size);

    long countAllForAdmin(AppointmentStatus status);

    void updateScheduleAndStatus(UUID id,
                                 Instant startAt,
                                 Instant endAt,
                                 AppointmentStatus status,
                                 String meetingLocation,
                                 String sellerResponse,
                                 UUID cancelledByUserId,
                                 Instant updatedAt);
}
