package com.realestate.presentation.api;

import com.realestate.domain.entity.AgreementAcceptance;
import com.realestate.domain.entity.CommissionAgreement;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.agreement.AgreementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class AgreementApiController {

    public record AcceptAgreementBody(String agreementType, UUID propertyId, UUID transactionId) {}
    public record AgreementDraftBody(String agreementType, String version, String title, String summary, String content, BigDecimal commissionRate) {}
    public record PublishAgreementBody(Instant effectiveDate) {}

    private final AgreementService agreementService;

    public AgreementApiController(AgreementService agreementService) {
        this.agreementService = agreementService;
    }

    @GetMapping("/agreements/{type}/current")
    public ResponseEntity<ApiResponse<CommissionAgreement>> getCurrent(@PathVariable String type) {
        return ResponseEntity.ok(ApiResponse.ok("Current agreement", agreementService.getCurrentAgreement(type)));
    }

    @GetMapping("/agreements/{type}/versions")
    public ResponseEntity<ApiResponse<List<CommissionAgreement>>> listVersions(@PathVariable String type) {
        return ResponseEntity.ok(ApiResponse.ok("Agreement versions", agreementService.listVersions(type)));
    }

    @GetMapping("/agreements/{type}/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable String type) {
        CommissionAgreement current = agreementService.getCurrentAgreement(type);
        var acceptance = agreementService.getCurrentAcceptance(user.getUserId(), type);
        return ResponseEntity.ok(ApiResponse.ok("Agreement acceptance status", Map.of(
                "accepted", acceptance.isPresent(),
                "currentAgreement", current,
                "acceptance", acceptance.orElse(null)
        )));
    }

    @PostMapping("/agreements/acceptances")
    public ResponseEntity<ApiResponse<AgreementAcceptance>> accept(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody AcceptAgreementBody body) {
        String role = user.getAuthorities().stream()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .findFirst().orElse("BUYER");
        AgreementAcceptance acc = agreementService.acceptCurrentAgreement(
                user.getUserId(), role, body.agreementType(), body.propertyId(), body.transactionId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Agreement acceptance recorded", acc));
    }

    @GetMapping("/agreements/acceptances/my")
    public ResponseEntity<ApiResponse<List<AgreementAcceptance>>> myAcceptances(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("My agreement acceptances",
                agreementService.listMyAcceptances(user.getUserId())));
    }

    @PostMapping("/admin/agreements")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CommissionAgreement>> createDraft(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @RequestBody AgreementDraftBody body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Agreement draft created",
                agreementService.createDraftVersion(admin.getUserId(), body.agreementType(), body.version(),
                        body.title(), body.summary(), body.content(), body.commissionRate())));
    }

    @PutMapping("/admin/agreements/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CommissionAgreement>> updateDraft(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @RequestBody AgreementDraftBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Agreement draft updated",
                agreementService.updateDraftVersion(admin.getUserId(), id, body.title(), body.summary(),
                        body.content(), body.commissionRate())));
    }

    @PostMapping("/admin/agreements/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CommissionAgreement>> publish(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @RequestBody(required = false) PublishAgreementBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Agreement version published",
                agreementService.publishVersion(admin.getUserId(), id, body != null ? body.effectiveDate() : null)));
    }

    @GetMapping("/admin/agreements/{type}/acceptances")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<AgreementAcceptance>>> adminAcceptances(@PathVariable String type) {
        return ResponseEntity.ok(ApiResponse.ok("Agreement acceptances",
                agreementService.listAcceptancesByType(type)));
    }
}
