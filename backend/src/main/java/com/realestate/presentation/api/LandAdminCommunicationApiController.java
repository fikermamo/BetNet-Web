package com.realestate.presentation.api;

import com.realestate.domain.enums.CommunicationChannel;
import com.realestate.domain.enums.CommunicationStatus;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.LandAdminDtos.InboundEmailWebhookPayload;
import com.realestate.presentation.dto.LandAdminDtos.LandAdminCommunicationView;
import com.realestate.presentation.dto.LandAdminDtos.LandAdminOfficeRequest;
import com.realestate.presentation.dto.LandAdminDtos.LandAdminOfficeView;
import com.realestate.presentation.dto.LandAdminDtos.RecordManualCommunicationRequest;
import com.realestate.presentation.dto.LandAdminDtos.SendLandAdminEmailRequest;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.landadmin.LandAdminCommunicationService;
import com.realestate.service.landadmin.LandAdminCommunicationService.AuthorizedAttachmentDownload;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/land-admin")
public class LandAdminCommunicationApiController {

    private final LandAdminCommunicationService service;

    public LandAdminCommunicationApiController(LandAdminCommunicationService service) {
        this.service = service;
    }

    @GetMapping("/offices")
    @PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
    public ResponseEntity<ApiResponse<List<LandAdminOfficeView>>> listOffices(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(ApiResponse.ok("Land administration offices retrieved",
                service.listOffices(search, activeOnly)));
    }

    @PostMapping("/offices")
    @PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
    public ResponseEntity<ApiResponse<LandAdminOfficeView>> createOffice(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @Valid @RequestBody LandAdminOfficeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Land administration office registered",
                        service.createOffice(admin.getUserId(), request)));
    }

    @PutMapping("/offices/{officeId:[0-9a-fA-F\\-]{36}}")
    @PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
    public ResponseEntity<ApiResponse<LandAdminOfficeView>> updateOffice(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID officeId,
            @Valid @RequestBody LandAdminOfficeRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Land administration office updated",
                service.updateOffice(admin.getUserId(), officeId, request)));
    }

    @GetMapping("/verifications/{verificationId:[0-9a-fA-F\\-]{36}}/communications")
    @PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
    public ResponseEntity<ApiResponse<List<LandAdminCommunicationView>>> listTimeline(
            @PathVariable UUID verificationId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) CommunicationChannel channel,
            @RequestParam(required = false) CommunicationStatus status) {
        return ResponseEntity.ok(ApiResponse.ok("Communication timeline retrieved",
                service.listTimeline(verificationId, search, channel, status)));
    }

    @PostMapping(value = "/verifications/{verificationId:[0-9a-fA-F\\-]{36}}/email",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
    public ResponseEntity<ApiResponse<LandAdminCommunicationView>> sendOfficialEmail(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID verificationId,
            @Valid @RequestPart("request") SendLandAdminEmailRequest request,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        LandAdminCommunicationView result = service.sendOfficialEmail(admin.getUserId(), verificationId, request, files);
        String msg = result.status() == CommunicationStatus.SENT
                ? "Official ownership verification email sent"
                : "Email delivery failed: " + result.failureReason();
        return ResponseEntity.ok(ApiResponse.ok(msg, result));
    }

    @PostMapping(value = "/verifications/{verificationId:[0-9a-fA-F\\-]{36}}/manual",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
    public ResponseEntity<ApiResponse<LandAdminCommunicationView>> recordManualCommunication(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID verificationId,
            @Valid @RequestPart("request") RecordManualCommunicationRequest request,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Manual communication recorded",
                        service.recordManualCommunication(admin.getUserId(), verificationId, request, files)));
    }

    @PostMapping("/inbound/webhook")
    public ResponseEntity<ApiResponse<LandAdminCommunicationView>> inboundWebhook(
            @RequestHeader(value = "X-Webhook-Secret", required = false) String secret,
            @RequestBody InboundEmailWebhookPayload payload) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Inbound office reply recorded",
                        service.receiveInboundEmailWebhook(secret, payload, null)));
    }

    @GetMapping("/communications/{communicationId:[0-9a-fA-F\\-]{36}}/attachments/{index:[0-9]+}")
    @PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
    public ResponseEntity<Resource> downloadAttachment(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID communicationId,
            @PathVariable int index) {
        AuthorizedAttachmentDownload download = service.downloadAttachment(admin.getUserId(), communicationId, index);
        MediaType mediaType = MediaType.parseMediaType(download.meta().contentType());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(download.meta().originalFilename(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(download.resource());
    }
}
