package com.realestate.presentation.api;

import com.realestate.domain.enums.InspectionResult;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.PropertyDtos.AssignInspectionRequest;
import com.realestate.presentation.dto.PropertyDtos.InspectionView;
import com.realestate.presentation.dto.PropertyDtos.ScheduleInspectionRequest;
import com.realestate.presentation.dto.PropertyDtos.SubmitInspectionReportRequest;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.property.InspectionService;
import com.realestate.service.property.InspectionService.AuthorizedInspectionEvidence;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inspections")
public class InspectionApiController {

    private final InspectionService inspectionService;

    public InspectionApiController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @GetMapping("/my-assignments")
    @PreAuthorize("hasRole('INSPECTOR')")
    public ResponseEntity<ApiResponse<PagedResponse<InspectionView>>> myAssignments(
            @AuthenticationPrincipal AuthenticatedUser inspector,
            @RequestParam(required = false) InspectionResult result,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Assigned inspections retrieved",
                inspectionService.listMyAssignments(inspector.getUserId(), result, page, size)));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
    public ResponseEntity<ApiResponse<PagedResponse<InspectionView>>> listAllForAdmin(
            @RequestParam(required = false) InspectionResult result,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Property inspections retrieved",
                inspectionService.listAllForAdmin(result, page, size)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
    public ResponseEntity<ApiResponse<InspectionView>> assign(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @Valid @RequestBody AssignInspectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Inspector assigned",
                        inspectionService.assignInspection(admin.getUserId(), request)));
    }

    @GetMapping("/{inspectionId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<InspectionView>> getDetail(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID inspectionId) {
        return ResponseEntity.ok(ApiResponse.ok("Inspection details retrieved",
                inspectionService.getPermittedInspection(actor.getUserId(), actor.getPermissions(), inspectionId)));
    }

    @PatchMapping("/{inspectionId:[0-9a-fA-F\\-]{36}}/schedule")
    public ResponseEntity<ApiResponse<InspectionView>> schedule(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID inspectionId,
            @Valid @RequestBody ScheduleInspectionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Inspection scheduled",
                inspectionService.scheduleInspection(
                        actor.getUserId(), actor.getPermissions(), inspectionId, request)));
    }

    @PostMapping(value = "/{inspectionId:[0-9a-fA-F\\-]{36}}/report", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('INSPECTOR')")
    public ResponseEntity<ApiResponse<InspectionView>> submitJsonReport(
            @AuthenticationPrincipal AuthenticatedUser inspector,
            @PathVariable UUID inspectionId,
            @Valid @RequestBody SubmitInspectionReportRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Inspection findings submitted",
                inspectionService.submitReport(inspector.getUserId(), inspectionId, request, null)));
    }

    @PostMapping(value = "/{inspectionId:[0-9a-fA-F\\-]{36}}/report", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('INSPECTOR')")
    public ResponseEntity<ApiResponse<InspectionView>> submitMultipartReport(
            @AuthenticationPrincipal AuthenticatedUser inspector,
            @PathVariable UUID inspectionId,
            @RequestParam("result") InspectionResult result,
            @RequestParam("findings") String findings,
            @RequestPart(value = "evidence", required = false) MultipartFile evidence) {
        SubmitInspectionReportRequest request = new SubmitInspectionReportRequest(result, findings, null);
        return ResponseEntity.ok(ApiResponse.ok("Inspection findings submitted",
                inspectionService.submitReport(inspector.getUserId(), inspectionId, request, evidence)));
    }

    @GetMapping("/{inspectionId:[0-9a-fA-F\\-]{36}}/report")
    public ResponseEntity<ApiResponse<InspectionView>> getReport(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID inspectionId) {
        return ResponseEntity.ok(ApiResponse.ok("Inspection report retrieved",
                inspectionService.getPermittedInspection(actor.getUserId(), actor.getPermissions(), inspectionId)));
    }

    @GetMapping("/{inspectionId:[0-9a-fA-F\\-]{36}}/evidence/{index:[0-9]+}")
    public ResponseEntity<Resource> downloadEvidence(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID inspectionId,
            @PathVariable int index) {
        AuthorizedInspectionEvidence evidence = inspectionService.loadEvidenceForDownload(
                actor.getUserId(), actor.getPermissions(), inspectionId, index);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment().filename(evidence.filename()).build());
        return ResponseEntity.ok()
                .headers(headers)
                .contentType(evidence.contentType())
                .body(evidence.resource());
    }
}
