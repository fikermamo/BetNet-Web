package com.realestate.presentation.api;

import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.SellerDtos.SellerAdminDetailView;
import com.realestate.presentation.dto.SellerDtos.SellerAdminSummaryView;
import com.realestate.presentation.dto.SellerDtos.SellerDocumentView;
import com.realestate.presentation.dto.SellerDtos.SellerProfileView;
import com.realestate.presentation.dto.SellerDtos.SellerRequirementsView;
import com.realestate.presentation.dto.SellerDtos.SellerVerificationDecisionRequest;
import com.realestate.presentation.dto.SellerDtos.SellerVerificationHistoryView;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.seller.SellerService;
import com.realestate.service.seller.SellerService.AuthorizedDocumentDownload;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/seller-verifications")
public class SellerVerificationApiController {

    private final SellerService sellerService;

    public SellerVerificationApiController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @GetMapping("/requirements")
    public ResponseEntity<ApiResponse<Map<SellerType, List<DocumentType>>>> requirementsMatrix() {
        return ResponseEntity.ok(ApiResponse.ok("Seller document requirements retrieved",
                sellerService.getAllRequirements()));
    }

    @GetMapping("/me/requirements")
    public ResponseEntity<ApiResponse<SellerRequirementsView>> myRequirements(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) SellerType sellerType) {
        return ResponseEntity.ok(ApiResponse.ok("Seller verification requirements",
                sellerService.getRequirementsSummary(user.getUserId(), sellerType)));
    }

    @PostMapping("/submit")
    public ResponseEntity<ApiResponse<SellerProfileView>> submitVerification(
            @AuthenticationPrincipal AuthenticatedUser user) {
        SellerProfileView view = sellerService.submitVerificationApplication(user.getUserId());
        return ResponseEntity.ok(ApiResponse.ok("Seller verification application submitted", view));
    }

    @GetMapping("/me/history")
    public ResponseEntity<ApiResponse<List<SellerVerificationHistoryView>>> myHistory(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Seller verification history",
                sellerService.getMyVerificationHistory(user.getUserId())));
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<SellerDocumentView>> submitDocument(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam("file") MultipartFile file) {
        SellerDocumentView view = sellerService.uploadVerificationDocument(user.getUserId(), documentType, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Verification document submitted", view));
    }

    @PutMapping(value = "/documents/{documentId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<SellerDocumentView>> replaceDocument(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID documentId,
            @RequestParam("file") MultipartFile file) {
        SellerDocumentView view = sellerService.replaceVerificationDocument(user.getUserId(), documentId, file);
        return ResponseEntity.ok(ApiResponse.ok("Verification document replaced", view));
    }

    @DeleteMapping("/documents/{documentId}")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID documentId) {
        sellerService.deleteVerificationDocument(user.getUserId(), documentId);
        return ResponseEntity.ok(ApiResponse.ok("Verification document removed", null));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<SellerProfileView>> myStatus(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Seller verification status", sellerService.getMyProfile(user.getUserId())));
    }

    @GetMapping("/me/documents")
    public ResponseEntity<ApiResponse<List<SellerDocumentView>>> myDocuments(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Seller verification documents", sellerService.getMyDocuments(user.getUserId())));
    }

    @GetMapping("/documents/{documentId}/download")
    public ResponseEntity<Resource> downloadDocument(@AuthenticationPrincipal AuthenticatedUser user,
                                                     @PathVariable UUID documentId) {
        AuthorizedDocumentDownload download = sellerService.loadDocumentForDownload(
                user.getUserId(), user.getPermissions(), documentId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(download.metadata().originalFilename())
                .build());
        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType(download.metadata().contentType()))
                .body(download.resource());
    }

    @GetMapping("/admin/pending")
    @PreAuthorize("hasAuthority('PERM_REVIEW_SELLER')")
    public ResponseEntity<ApiResponse<PagedResponse<SellerAdminSummaryView>>> listSellersForReview(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) VerificationStatus status,
            @RequestParam(required = false) SellerType sellerType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Seller verification records",
                sellerService.listSellersForAdmin(search, status, sellerType, page, size)));
    }

    @GetMapping("/{sellerId}")
    @PreAuthorize("hasAuthority('PERM_REVIEW_SELLER')")
    public ResponseEntity<ApiResponse<SellerAdminDetailView>> getSellerDetail(@PathVariable UUID sellerId) {
        return ResponseEntity.ok(ApiResponse.ok("Seller verification details",
                sellerService.getSellerDetailForAdmin(sellerId)));
    }

    @PatchMapping("/{sellerId}/decision")
    @PreAuthorize("hasAuthority('PERM_REVIEW_SELLER')")
    public ResponseEntity<ApiResponse<SellerProfileView>> decide(
            @AuthenticationPrincipal AuthenticatedUser reviewer,
            @PathVariable UUID sellerId,
            @Valid @RequestBody SellerVerificationDecisionRequest request) {
        SellerProfileView updated = sellerService.decideVerification(reviewer.getUserId(), sellerId, request);
        return ResponseEntity.ok(ApiResponse.ok("Seller verification decision recorded", updated));
    }
}
