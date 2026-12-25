package com.realestate.domain.entity;

import com.realestate.domain.enums.AppointmentStatus;

import java.time.Instant;
import java.util.UUID;

public record Appointment(
        UUID id,
        UUID inquiryId,
        Instant requestedStartAt,
        Instant requestedEndAt,
        AppointmentStatus appointmentStatus,
        String meetingLocation,
        String sellerResponse,
        UUID cancelledByUserId,
        Instant createdAt,
        Instant updatedAt
) {
}
