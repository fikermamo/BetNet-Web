package com.realestate.presentation.api;

import com.realestate.domain.entity.CommissionPayment;
import com.realestate.domain.entity.PurchaseRequest;
import com.realestate.domain.entity.SaleTransaction;
import com.realestate.domain.entity.TransactionDispute;
import com.realestate.domain.entity.TransactionDocument;
import com.realestate.domain.entity.TransactionEvent;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.sale.SaleTransactionService;
import com.realestate.service.sale.SaleTransactionService.CommissionBreakdown;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class SaleTransactionApiController {

    public record CreatePurchaseRequestBody(UUID propertyId, BigDecimal offeredPrice, String conditions) {}
    public record DecisionBody(String note) {}
    public record InitiatePaymentBody(String providerName, String reference) {}
    public record AdminPaymentBody(boolean confirmed, String note) {}
    public record AdminSettleBody(BigDecimal settledAmount, String note) {}
    public record CommissionRateBody(BigDecimal rate) {}
    public record PriceProposalBody(BigDecimal proposedPrice, boolean confirm) {}
    public record DisputeBody(String reason, String description) {}
    public record DisputeReviewBody(UUID disputeId, String status, String response) {}

    private final SaleTransactionService saleService;

    public SaleTransactionApiController(SaleTransactionService saleService) {
        this.saleService = saleService;
    }

    @PostMapping("/purchase-requests")
    public ResponseEntity<ApiResponse<PurchaseRequest>> createPurchaseRequest(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody CreatePurchaseRequestBody body) {
        PurchaseRequest created = saleService.createPurchaseRequest(
                user.getUserId(), body.propertyId(), body.offeredPrice(), body.conditions());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Purchase request submitted", created));
    }

    @GetMapping("/purchase-requests/buyer")
    public ResponseEntity<ApiResponse<List<PurchaseRequest>>> myBuyerRequests(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Buyer purchase requests",
                saleService.listMyBuyerRequests(user.getUserId())));
    }

    @GetMapping("/purchase-requests/seller")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ApiResponse<List<PurchaseRequest>>> mySellerRequests(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Seller purchase requests",
                saleService.listMySellerRequests(user.getUserId())));
    }

    @PostMapping("/purchase-requests/{id}/accept")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ApiResponse<SaleTransaction>> acceptRequest(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody(required = false) DecisionBody body) {
        SaleTransaction tx = saleService.acceptPurchaseRequest(
                user.getUserId(), id, body != null ? body.note() : null);
        return ResponseEntity.ok(ApiResponse.ok("Purchase request accepted and transaction initiated", tx));
    }

    @PostMapping("/purchase-requests/{id}/reject")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ApiResponse<PurchaseRequest>> rejectRequest(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody(required = false) DecisionBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Purchase request rejected",
                saleService.rejectPurchaseRequest(user.getUserId(), id, body != null ? body.note() : null)));
    }

    @GetMapping("/transactions/buyer")
    public ResponseEntity<ApiResponse<List<SaleTransaction>>> buyerTransactions(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Buyer transactions",
                saleService.listBuyerTransactions(user.getUserId())));
    }

    @GetMapping("/transactions/seller")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ApiResponse<List<SaleTransaction>>> sellerTransactions(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Seller transactions",
                saleService.listSellerTransactions(user.getUserId())));
    }

    @PostMapping("/transactions/{id}/pay")
    public ResponseEntity<ApiResponse<SaleTransaction>> initiatePayment(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody(required = false) InitiatePaymentBody body) {
        SaleTransaction tx = saleService.initiateBuyerPayment(
                user.getUserId(), id,
                body != null ? body.providerName() : "DEMO_GATEWAY",
                body != null ? body.reference() : null);
        return ResponseEntity.ok(ApiResponse.ok("Payment initiated", tx));
    }

    @GetMapping("/transactions/{id}/events")
    public ResponseEntity<ApiResponse<List<TransactionEvent>>> transactionEvents(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id) {
        boolean isAdmin = user.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return ResponseEntity.ok(ApiResponse.ok("Transaction events",
                saleService.listEventsForUser(user.getUserId(), isAdmin, id)));
    }

    @GetMapping("/admin/transactions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SaleTransaction>>> adminListTransactions() {
        return ResponseEntity.ok(ApiResponse.ok("All sale transactions",
                saleService.listAllTransactionsForAdmin()));
    }

    @PostMapping("/admin/transactions/{id}/payment-status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SaleTransaction>> adminPaymentStatus(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @RequestBody AdminPaymentBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Transaction payment status updated",
                saleService.adminUpdatePaymentStatus(admin.getUserId(), id, body.confirmed(), body.note())));
    }

    @PostMapping("/admin/transactions/{id}/settle")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SaleTransaction>> adminSettle(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @RequestBody(required = false) AdminSettleBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Transaction transfer completed and settled",
                saleService.adminCompleteTransferAndSettle(
                        admin.getUserId(), id,
                        body != null ? body.settledAmount() : null,
                        body != null ? body.note() : null)));
    }

    @GetMapping("/admin/commission-rate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, BigDecimal>>> getCommissionRate() {
        return ResponseEntity.ok(ApiResponse.ok("Current commission rate",
                Map.of("rate", saleService.getCommissionRate())));
    }

    @PutMapping("/admin/commission-rate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, BigDecimal>>> updateCommissionRate(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @RequestBody CommissionRateBody body) {
        BigDecimal updated = saleService.updateCommissionRate(admin.getUserId(), body.rate());
        return ResponseEntity.ok(ApiResponse.ok("Commission rate updated", Map.of("rate", updated)));
    }

    @GetMapping("/transactions/{id}/commission")
    public ResponseEntity<ApiResponse<CommissionBreakdown>> commissionBreakdown(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Commission breakdown",
                saleService.getCommissionBreakdown(user.getUserId(), hasAdminRole(user), id)));
    }

    @PostMapping("/transactions/{id}/price-proposals")
    public ResponseEntity<ApiResponse<SaleTransaction>> proposePrice(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody PriceProposalBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Price proposal recorded",
                saleService.proposeOrConfirmPrice(user.getUserId(), id, body.proposedPrice(), body.confirm())));
    }

    @PostMapping("/transactions/{id}/documents")
    public ResponseEntity<ApiResponse<TransactionDocument>> uploadDocument(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "SALE_AGREEMENT") String documentType,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Document uploaded",
                saleService.uploadTransactionDocument(user.getUserId(), id, documentType, file)));
    }

    @GetMapping("/transactions/{id}/documents")
    public ResponseEntity<ApiResponse<List<TransactionDocument>>> listDocuments(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Transaction documents",
                saleService.listTransactionDocuments(user.getUserId(), hasAdminRole(user), id)));
    }

    @GetMapping("/transactions/documents/{docId}/file")
    public ResponseEntity<Resource> downloadDocument(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID docId) {
        var doc = saleService.downloadTransactionDocument(user.getUserId(), hasAdminRole(user), docId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.metadata().contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + doc.metadata().originalFilename() + "\"")
                .body(doc.resource());
    }

    @PostMapping("/transactions/{id}/commission-payments")
    public ResponseEntity<ApiResponse<CommissionPayment>> submitCommissionPayment(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestParam(required = false) String partyRole,
            @RequestParam(defaultValue = "BANK_TRANSFER") String paymentMethod,
            @RequestParam String referenceNumber,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Commission payment submitted",
                saleService.submitCommissionPayment(user.getUserId(), id, partyRole, paymentMethod, referenceNumber, file)));
    }

    @GetMapping("/transactions/{id}/commission-payments")
    public ResponseEntity<ApiResponse<List<CommissionPayment>>> listCommissionPayments(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Commission payments",
                saleService.listCommissionPayments(user.getUserId(), hasAdminRole(user), id)));
    }

    @GetMapping("/admin/commission-payments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<CommissionPayment>>> adminListCommissionPayments() {
        return ResponseEntity.ok(ApiResponse.ok("All commission payments",
                saleService.listAllCommissionPaymentsForAdmin()));
    }

    @PostMapping("/admin/commission-payments/{paymentId}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CommissionPayment>> adminVerifyCommission(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID paymentId,
            @RequestBody(required = false) DecisionBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Commission payment verified",
                saleService.adminVerifyCommissionPayment(admin.getUserId(), paymentId, true, body != null ? body.note() : null)));
    }

    @PostMapping("/admin/commission-payments/{paymentId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CommissionPayment>> adminRejectCommission(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID paymentId,
            @RequestBody DecisionBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Commission payment rejected",
                saleService.adminVerifyCommissionPayment(admin.getUserId(), paymentId, false, body.note())));
    }

    @PostMapping("/transactions/{id}/handover-confirmations")
    public ResponseEntity<ApiResponse<SaleTransaction>> confirmHandover(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Handover confirmation recorded",
                saleService.confirmHandover(user.getUserId(), id)));
    }

    @PostMapping("/transactions/{id}/disputes")
    public ResponseEntity<ApiResponse<TransactionDispute>> openDispute(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestBody DisputeBody body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Dispute recorded",
                saleService.openDispute(user.getUserId(), id, body.reason(), body.description())));
    }

    @GetMapping("/transactions/{id}/disputes")
    public ResponseEntity<ApiResponse<List<TransactionDispute>>> listDisputes(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Transaction disputes",
                saleService.listDisputes(user.getUserId(), hasAdminRole(user), id)));
    }

    @PostMapping("/admin/transactions/{id}/disputes/review")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TransactionDispute>> adminReviewDispute(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @RequestBody DisputeReviewBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Dispute reviewed",
                saleService.adminReviewDispute(admin.getUserId(), body.disputeId(), id, body.status(), body.response())));
    }

    @PostMapping("/admin/transactions/{id}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SaleTransaction>> adminCompleteSale(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @RequestBody(required = false) DecisionBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Transaction completed and property marked SOLD",
                saleService.adminCompleteSale(admin.getUserId(), id, body != null ? body.note() : null)));
    }

    private boolean hasAdminRole(AuthenticatedUser user) {
        return user.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
