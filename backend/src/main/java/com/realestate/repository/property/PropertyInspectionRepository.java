package com.realestate.repository.property;

import com.realestate.domain.entity.PropertyInspection;
import com.realestate.domain.enums.InspectionResult;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyInspectionRepository {

    record InspectionSummaryRow(
            PropertyInspection inspection,
            String propertyTitle,
            String propertyCity,
            String inspectorName,
            String inspectorEmail
    ) {
    }

    void insert(PropertyInspection inspection);

    Optional<InspectionSummaryRow> findSummaryById(UUID inspectionId);

    List<InspectionSummaryRow> findByPropertyId(UUID propertyId);

    List<InspectionSummaryRow> findByInspectorId(UUID inspectorId, InspectionResult result, int page, int size);

    long countByInspectorId(UUID inspectorId, InspectionResult result);

    List<InspectionSummaryRow> findAllForAdmin(InspectionResult result, int page, int size);

    long countAllForAdmin(InspectionResult result);

    int updateSchedule(UUID inspectionId, Instant scheduledAt, Instant updatedAt);

    int submitReport(UUID inspectionId,
                     Instant inspectionDate,
                     InspectionResult result,
                     String findings,
                     String evidenceFileKeysJson,
                     Instant updatedAt);

    boolean hasPassedInspection(UUID propertyId);

    boolean isInspectorAssignedToProperty(UUID inspectorId, UUID propertyId);
}
