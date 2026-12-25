package com.realestate.presentation.api;

import com.realestate.exception.AppException;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.BankAccountConfigView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.InitiatePaymentRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentDetailView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubmitManualPaymentRequest;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.payment.PaymentService;
import com.realestate.service.payment.PaymentService.ReceiptDownload;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentApiController {

    private final PaymentService paymentService;

    public PaymentApiController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/bank-account")
    public ResponseEntity<ApiResponse<BankAccountConfigView>> activeBankAccount() {
        BankAccountConfigView view = paymentService.getActiveBankAccount()
                .orElseThrow(() -> AppException.notFound("Bank transfer account details are not configured"));
        return ResponseEntity.ok(ApiResponse.ok("Bank account details retrieved", view));
    }

    @PostMapping("/initiate")
    public ResponseEntity<ApiResponse<PaymentView>> initiate(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @Valid @RequestBody InitiatePaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payment request created",
                        paymentService.initiatePayment(seller.getUserId(), request)));
    }

    @PostMapping(value = "/{paymentId:[0-9a-fA-F\\-]{36}}/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PaymentDetailView>> submitManualProof(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID paymentId,
            @RequestParam String payerName,
            @RequestParam String bankTransactionId,
            @RequestParam BigDecimal submittedAmount,
            @RequestParam String paymentDate,
            @RequestPart("receipt") MultipartFile receipt) {
        Instant parsedDate = parsePaymentDate(paymentDate);
        SubmitManualPaymentRequest request = new SubmitManualPaymentRequest(
                payerName, bankTransactionId, submittedAmount, parsedDate);
        return ResponseEntity.ok(ApiResponse.ok("Payment proof submitted for verification",
                paymentService.submitManualPayment(seller.getUserId(), paymentId, request, receipt)));
    }

    @PostMapping("/{paymentId:[0-9a-fA-F\\-]{36}}/retry")
    public ResponseEntity<ApiResponse<PaymentView>> retryRejected(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID paymentId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("New payment attempt created",
                        paymentService.retryRejectedPayment(seller.getUserId(), paymentId)));
    }

    @GetMapping("/{paymentId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<PaymentDetailView>> getStatus(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID paymentId) {
        return ResponseEntity.ok(ApiResponse.ok("Payment status retrieved",
                paymentService.getPermittedPayment(actor.getUserId(), actor.getPermissions(), paymentId)));
    }

    @GetMapping("/{paymentId:[0-9a-fA-F\\-]{36}}/receipt")
    public ResponseEntity<Resource> downloadReceipt(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID paymentId) {
        ReceiptDownload download = paymentService.loadReceipt(
                actor.getUserId(), actor.getPermissions(), paymentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(download.filename()).build().toString())
                .body(download.resource());
    }

    @GetMapping("/me/history")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentView>>> myHistory(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Payment history retrieved",
                paymentService.listMyPayments(seller.getUserId(), page, size)));
    }

    private static Instant parsePaymentDate(String raw) {
        if (raw == null || raw.isBlank()) {
            throw AppException.badRequest("Payment date is required", "paymentDate");
        }
        String trimmed = raw.trim();
        try {
            return Instant.parse(trimmed);
        } catch (RuntimeException ignored) {
            try {
                return LocalDate.parse(trimmed).atStartOfDay(ZoneOffset.UTC).toInstant();
            } catch (RuntimeException ex) {
                throw AppException.badRequest("Provide a valid payment date (YYYY-MM-DD or ISO-8601)", "paymentDate");
            }
        }
    }
}
