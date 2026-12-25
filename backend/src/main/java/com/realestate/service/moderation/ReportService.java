package com.realestate.service.moderation;

import com.realestate.domain.entity.Report;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.NotificationType;
import com.realestate.domain.enums.ReportStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.EngagementDtos.CreateReportRequest;
import com.realestate.presentation.dto.EngagementDtos.ReportView;
import com.realestate.presentation.dto.EngagementDtos.ResolveReportRequest;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.repository.moderation.ReportRepository;
import com.realestate.repository.moderation.ReportRepository.ReportSummaryRow;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.engagement.NotificationService;
import com.realestate.service.property.PropertyVerificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final PropertyVerificationService propertyVerificationService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public ReportService(ReportRepository reportRepository,
                         PropertyRepository propertyRepository,
                         UserRepository userRepository,
                         PropertyVerificationService propertyVerificationService,
                         NotificationService notificationService,
                         AuditService auditService) {
        this.reportRepository = reportRepository;
        this.propertyRepository = propertyRepository;
        this.userRepository = userRepository;
        this.propertyVerificationService = propertyVerificationService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public ReportView submitReport(UUID reporterId, CreateReportRequest request) {
        if (request.propertyId() == null && request.reportedUserId() == null) {
            throw AppException.badRequest("Report must target either a property or a user account");
        }
        if (request.propertyId() != null) {
            propertyRepository.findById(request.propertyId())
                    .orElseThrow(() -> AppException.notFound("Reported property not found"));
        }
        if (request.reportedUserId() != null) {
            if (request.reportedUserId().equals(reporterId)) {
                throw AppException.badRequest("You cannot report your own account");
            }
            userRepository.findById(request.reportedUserId())
                    .orElseThrow(() -> AppException.notFound("Reported user account not found"));
        }

        Instant now = Instant.now();
        UUID id = UUID.randomUUID();
        reportRepository.insert(new Report(
                id,
                reporterId,
                request.propertyId(),
                request.reportedUserId(),
                request.reason().trim(),
                request.description().trim(),
                ReportStatus.PENDING,
                null,
                null,
                now,
                now
        ));

        auditService.record(reporterId, "MODERATION_REPORT_SUBMITTED", "REPORT", id,
                Map.of("reason", request.reason().trim()));
        return toView(reportRepository.findById(id).orElseThrow());
    }

    public PagedResponse<ReportView> listAllForAdmin(ReportStatus status, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<ReportView> items = reportRepository.findAllForAdmin(status, safePage, safeSize)
                .stream().map(this::toView).toList();
        long total = reportRepository.countAllForAdmin(status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    @Transactional
    public ReportView resolveReport(UUID reviewerId, UUID reportId, ResolveReportRequest request) {
        ReportSummaryRow row = reportRepository.findById(reportId)
                .orElseThrow(() -> AppException.notFound("Moderation report not found"));
        Report report = row.report();

        if (request.reportStatus() != ReportStatus.UNDER_REVIEW
                && request.reportStatus() != ReportStatus.RESOLVED
                && request.reportStatus() != ReportStatus.DISMISSED) {
            throw AppException.badRequest("Report resolution status must be UNDER_REVIEW, RESOLVED, or DISMISSED");
        }

        Instant now = Instant.now();
        reportRepository.updateResolution(reportId, request.reportStatus(), request.resolution().trim(), reviewerId, now);

        if (request.suspendProperty() && report.propertyId() != null) {
            propertyVerificationService.updateAdminListingStatus(
                    reviewerId, report.propertyId(), ListingStatus.SUSPENDED,
                    "Suspended via moderation report resolution: " + request.resolution().trim());
        }

        auditService.record(reviewerId, "MODERATION_REPORT_RESOLVED", "REPORT", reportId,
                Map.of("status", request.reportStatus().name(), "suspendProperty", request.suspendProperty()));
        notificationService.notifySafely(
                report.reporterId(),
                NotificationType.MODERATION_UPDATE,
                "Moderation report updated",
                "Your report status is now " + request.reportStatus().name().replace('_', ' ') + ".",
                Map.of("reportId", reportId.toString())
        );

        return toView(reportRepository.findById(reportId).orElseThrow());
    }

    private ReportView toView(ReportSummaryRow row) {
        Report r = row.report();
        return new ReportView(
                r.id(),
                r.reporterId(),
                row.reporterName(),
                r.propertyId(),
                row.propertyTitle(),
                r.reportedUserId(),
                row.reportedUserName(),
                r.reason(),
                r.description(),
                r.reportStatus(),
                r.resolution(),
                r.reviewerId(),
                r.createdAt(),
                r.updatedAt()
        );
    }
}
