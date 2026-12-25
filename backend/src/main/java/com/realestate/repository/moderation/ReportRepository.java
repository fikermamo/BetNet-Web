package com.realestate.repository.moderation;

import com.realestate.domain.entity.Report;
import com.realestate.domain.enums.ReportStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReportRepository {

    record ReportSummaryRow(
            Report report,
            String reporterName,
            String propertyTitle,
            String reportedUserName
    ) {
    }

    void insert(Report report);

    Optional<ReportSummaryRow> findById(UUID reportId);

    List<ReportSummaryRow> findAllForAdmin(ReportStatus status, int page, int size);

    long countAllForAdmin(ReportStatus status);

    void updateResolution(UUID reportId,
                          ReportStatus status,
                          String resolution,
                          UUID reviewerId,
                          Instant updatedAt);
}
