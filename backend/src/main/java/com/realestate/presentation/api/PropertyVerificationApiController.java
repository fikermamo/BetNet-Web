package com.realestate.presentation.api;

import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.PropertyDtos.PropertyCardView;
import com.realestate.presentation.dto.PropertyDtos.PropertyDetailView;
import com.realestate.presentation.dto.PropertyDtos.PropertyVerificationDecisionRequest;
import com.realestate.presentation.dto.PropertyDtos.PropertyVerificationQueueView;
import com.realestate.presentation.dto.PropertyDtos.PropertyVerificationView;
import com.realestate.presentation.dto.PropertyDtos.RequestInformationRequest;
import com.realestate.presentation.dto.PropertyDtos.UpdateListingStatusRequest;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.property.PropertyService;
import com.realestate.service.property.PropertyVerificationService;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/property-verifications")
@PreAuthorize("hasAuthority('PERM_REVIEW_PROPERTY')")
public class PropertyVerificationApiController {

    private final PropertyVerificationService verificationService;
    private final PropertyService propertyService;

    public PropertyVerificationApiController(PropertyVerificationService verificationService,
                                             PropertyService propertyService) {
        this.verificationService = verificationService;
        this.propertyService = propertyService;
    }

    @GetMapping("/admin/pending")
    public ResponseEntity<ApiResponse<PagedResponse<PropertyVerificationQueueView>>> listQueue(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) VerificationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Property verification queue retrieved",
                verificationService.listQueue(search, status, page, size)));
    }

    @GetMapping("/admin/properties")
    public ResponseEntity<ApiResponse<PagedResponse<PropertyCardView>>> listProperties(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) PropertyType propertyType,
            @RequestParam(required = false) ListingStatus listingStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Properties retrieved",
                verificationService.listPropertiesForAdmin(search, propertyType, listingStatus, page, size)));
    }

    @GetMapping("/admin/properties/{propertyId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<PropertyDetailView>> getPropertyDetail(@PathVariable UUID propertyId) {
        return ResponseEntity.ok(ApiResponse.ok("Property details retrieved",
                propertyService.getAdminPropertyDetail(propertyId)));
    }

    @PatchMapping("/admin/properties/{propertyId:[0-9a-fA-F\\-]{36}}/status")
    public ResponseEntity<ApiResponse<PropertyDetailView>> updateListingStatus(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID propertyId,
            @Valid @RequestBody UpdateListingStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Administrative listing status updated",
                verificationService.updateAdminListingStatus(
                        admin.getUserId(), propertyId, request.listingStatus(), request.reason())));
    }

    @GetMapping("/{verificationId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<PropertyDetailView>> getVerificationDetail(@PathVariable UUID verificationId) {
        return ResponseEntity.ok(ApiResponse.ok("Property verification detail retrieved",
                verificationService.getVerificationPropertyDetail(verificationId)));
    }

    @PatchMapping("/{verificationId:[0-9a-fA-F\\-]{36}}/decision")
    public ResponseEntity<ApiResponse<PropertyVerificationView>> decide(
            @AuthenticationPrincipal AuthenticatedUser reviewer,
            @PathVariable UUID verificationId,
            @Valid @RequestBody PropertyVerificationDecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Property verification decision recorded",
                verificationService.decide(reviewer.getUserId(), verificationId, request)));
    }

    @PostMapping("/{propertyId:[0-9a-fA-F\\-]{36}}/request-information")
    public ResponseEntity<ApiResponse<PropertyVerificationView>> requestInformation(
            @AuthenticationPrincipal AuthenticatedUser reviewer,
            @PathVariable UUID propertyId,
            @Valid @RequestBody RequestInformationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Additional property information requested",
                verificationService.requestAdditionalInformation(
                        reviewer.getUserId(), propertyId, request.message())));
    }
}
