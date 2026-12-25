package com.realestate.service.property;

import com.realestate.domain.entity.PropertyInspection;
import com.realestate.domain.entity.PropertyVerification;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.InspectionResult;
import com.realestate.domain.enums.RoleName;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.PropertyDtos.AssignInspectionRequest;
import com.realestate.presentation.dto.PropertyDtos.InspectionView;
import com.realestate.presentation.dto.PropertyDtos.ScheduleInspectionRequest;
import com.realestate.presentation.dto.PropertyDtos.SubmitInspectionReportRequest;
import com.realestate.repository.property.PropertyInspectionRepository;
import com.realestate.repository.property.PropertyInspectionRepository.InspectionSummaryRow;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.property.PropertyVerificationRepository;
import com.realestate.repository.user.RoleRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.seller.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class InspectionService {

    public record AuthorizedInspectionEvidence(String filename, MediaType contentType, Resource resource) {
    }

    private final PropertyInspectionRepository inspectionRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final FileStorageService storageService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public InspectionService(PropertyInspectionRepository inspectionRepository,
                             PropertyRepository propertyRepository,
                             PropertyVerificationRepository verificationRepository,
                             UserRepository userRepository,
                             RoleRepository roleRepository,
                             FileStorageService storageService,
                             AuditService auditService,
                             ObjectMapper objectMapper) {
        this.inspectionRepository = inspectionRepository;
        this.propertyRepository = propertyRepository;
        this.verificationRepository = verificationRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.storageService = storageService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public InspectionView assignInspection(UUID adminId, AssignInspectionRequest request) {
        propertyRepository.findById(request.propertyId())
                .orElseThrow(() -> AppException.notFound("Property not found"));
        User inspector = userRepository.findById(request.inspectorId())
                .filter(u -> u.accountStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> AppException.badRequest("Active inspector account not found", "inspectorId"));

        Set<RoleName> roles = roleRepository.findRolesByUserId(inspector.id());
        if (!roles.contains(RoleName.INSPECTOR)) {
            throw AppException.badRequest("Selected user does not hold the INSPECTOR role", "inspectorId");
        }

        Instant now = Instant.now();
        UUID id = UUID.randomUUID();
        InspectionResult initialStatus = request.scheduledAt() != null
                ? InspectionResult.SCHEDULED
                : InspectionResult.PENDING;

        inspectionRepository.insert(new PropertyInspection(
                id,
                request.propertyId(),
                request.inspectorId(),
                request.scheduledAt(),
                null,
                initialStatus,
                null,
                "[]",
                now,
                now
        ));

        verificationRepository.findLatestByPropertyId(request.propertyId()).ifPresent(pv ->
                verificationRepository.updateDecision(
                        pv.id(),
                        pv.verificationStatus(),
                        pv.reviewerId(),
                        pv.reviewNotes(),
                        true,
                        pv.approvedAt(),
                        now
                ));

        auditService.record(adminId, "PROPERTY_INSPECTION_ASSIGNED", "PROPERTY_INSPECTION", id,
                Map.of("propertyId", request.propertyId().toString(), "inspectorId", request.inspectorId().toString()));
        return toView(inspectionRepository.findSummaryById(id).orElseThrow());
    }

    public PagedResponse<InspectionView> listMyAssignments(UUID inspectorId,
                                                           InspectionResult result,
                                                           int page,
                                                           int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        List<InspectionView> items = inspectionRepository
                .findByInspectorId(inspectorId, result, safePage, safeSize)
                .stream()
                .map(this::toView)
                .toList();
        long total = inspectionRepository.countByInspectorId(inspectorId, result);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public PagedResponse<InspectionView> listAllForAdmin(InspectionResult result, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<InspectionView> items = inspectionRepository.findAllForAdmin(result, safePage, safeSize)
                .stream()
                .map(this::toView)
                .toList();
        long total = inspectionRepository.countAllForAdmin(result);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public InspectionView getPermittedInspection(UUID actorId,
                                                 Set<AdminPermissionCode> permissions,
                                                 UUID inspectionId) {
        InspectionSummaryRow row = inspectionRepository.findSummaryById(inspectionId)
                .orElseThrow(() -> AppException.notFound("Inspection not found"));
        PropertySummaryRow prop = propertyRepository.findSummaryById(row.inspection().propertyId())
                .orElseThrow(() -> AppException.notFound("Property not found"));

        boolean isAssignedInspector = row.inspection().inspectorId().equals(actorId);
        boolean isAdminReviewer = permissions != null && permissions.contains(AdminPermissionCode.REVIEW_PROPERTY);
        boolean isPropertyOwner = prop.ownerUserId().equals(actorId);

        if (!isAssignedInspector && !isAdminReviewer && !isPropertyOwner) {
            throw AppException.forbidden("You are not authorized to access this property inspection");
        }
        return toView(row);
    }

    @Transactional
    public InspectionView scheduleInspection(UUID actorId,
                                             Set<AdminPermissionCode> permissions,
                                             UUID inspectionId,
                                             ScheduleInspectionRequest request) {
        InspectionSummaryRow row = inspectionRepository.findSummaryById(inspectionId)
                .orElseThrow(() -> AppException.notFound("Inspection not found"));
        boolean isAssignedInspector = row.inspection().inspectorId().equals(actorId);
        boolean isAdminReviewer = permissions != null && permissions.contains(AdminPermissionCode.REVIEW_PROPERTY);
        if (!isAssignedInspector && !isAdminReviewer) {
            throw AppException.forbidden("Only the assigned inspector or reviewing administrator can schedule this inspection");
        }

        Instant now = Instant.now();
        inspectionRepository.updateSchedule(inspectionId, request.scheduledAt(), now);
        auditService.record(actorId, "PROPERTY_INSPECTION_SCHEDULED", "PROPERTY_INSPECTION", inspectionId, Map.of());
        return toView(inspectionRepository.findSummaryById(inspectionId).orElseThrow());
    }

    @Transactional
    public InspectionView submitReport(UUID inspectorId,
                                       UUID inspectionId,
                                       SubmitInspectionReportRequest request,
                                       MultipartFile evidenceFile) {
        InspectionSummaryRow row = inspectionRepository.findSummaryById(inspectionId)
                .orElseThrow(() -> AppException.notFound("Inspection not found"));
        if (!row.inspection().inspectorId().equals(inspectorId)) {
            throw AppException.forbidden("Inspectors may only submit reports for inspections assigned to them");
        }
        if (request.result() != InspectionResult.COMPLETED
                && request.result() != InspectionResult.PASSED
                && request.result() != InspectionResult.FAILED) {
            throw AppException.badRequest("Inspection report result must be COMPLETED, PASSED, or FAILED", "result");
        }

        List<String> keys = new ArrayList<>(parseKeys(row.inspection().evidenceFileKeysJson()));
        if (evidenceFile != null && !evidenceFile.isEmpty()) {
            keys.add(storageService.storeInspectionEvidence(inspectionId, evidenceFile).privateFileKey());
        }

        Instant now = Instant.now();
        Instant inspectionDate = request.inspectionDate() != null ? request.inspectionDate() : now;
        String keysJson = objectMapper.writeValueAsString(keys);
        inspectionRepository.submitReport(
                inspectionId, inspectionDate, request.result(), request.findings().trim(), keysJson, now);

        // Inspectors submit findings only; final property verification approval stays strictly with Admin.
        auditService.record(inspectorId, "PROPERTY_INSPECTION_REPORT_SUBMITTED", "PROPERTY_INSPECTION", inspectionId,
                Map.of("result", request.result().name()));
        return toView(inspectionRepository.findSummaryById(inspectionId).orElseThrow());
    }

    public AuthorizedInspectionEvidence loadEvidenceForDownload(UUID actorId,
                                                                Set<AdminPermissionCode> permissions,
                                                                UUID inspectionId,
                                                                int index) {
        InspectionView view = getPermittedInspection(actorId, permissions, inspectionId);
        List<String> keys = view.evidenceFileKeys();
        if (index < 0 || index >= keys.size()) {
            throw AppException.notFound("Inspection evidence file not found");
        }
        String key = keys.get(index);
        String filename = Path.of(key).getFileName().toString();
        String lower = filename.toLowerCase(Locale.ROOT);
        MediaType type = MediaType.APPLICATION_OCTET_STREAM;
        if (lower.endsWith(".pdf")) {
            type = MediaType.APPLICATION_PDF;
        } else if (lower.endsWith(".png")) {
            type = MediaType.IMAGE_PNG;
        } else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            type = MediaType.IMAGE_JPEG;
        }
        return new AuthorizedInspectionEvidence(filename, type, storageService.loadAsResource(key));
    }

    private List<String> parseKeys(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        return objectMapper.readValue(json, new TypeReference<>() {});
    }

    private InspectionView toView(InspectionSummaryRow row) {
        PropertyInspection pi = row.inspection();
        return new InspectionView(
                pi.id(),
                pi.propertyId(),
                row.propertyTitle(),
                row.propertyCity(),
                pi.inspectorId(),
                row.inspectorName(),
                row.inspectorEmail(),
                pi.scheduledAt(),
                pi.inspectionDate(),
                pi.inspectionResult(),
                pi.findings(),
                parseKeys(pi.evidenceFileKeysJson()),
                pi.createdAt(),
                pi.updatedAt()
        );
    }
}
