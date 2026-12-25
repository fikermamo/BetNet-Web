package com.realestate.service.payment;

import com.realestate.domain.entity.BankAccountConfig;
import com.realestate.domain.entity.Payment;
import com.realestate.domain.entity.PaymentEvent;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.SubscriptionPlan;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.NotificationType;
import com.realestate.domain.enums.PaymentStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.BankAccountConfigView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.CreateSubscriptionRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.InitiatePaymentRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentDetailView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentEventView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubmitManualPaymentRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubscriptionView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.UpdateBankAccountRequest;
import com.realestate.repository.payment.BankAccountConfigRepository;
import com.realestate.repository.payment.PaymentRepository;
import com.realestate.repository.payment.PaymentRepository.PaymentSummaryRow;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.subscription.SubscriptionPlanRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.engagement.NotificationService;
import com.realestate.service.seller.FileStorageService;
import com.realestate.service.seller.FileStorageService.StoredFile;
import com.realestate.service.subscription.SubscriptionService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class PaymentService {

    public static final String BANK_TRANSFER_PROVIDER = "BANK_TRANSFER";

    private final PaymentRepository paymentRepository;
    private final BankAccountConfigRepository bankAccountConfigRepository;
    private final SubscriptionPlanRepository planRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final SubscriptionService subscriptionService;
    private final FileStorageService privateFileStorageService;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public record ReceiptDownload(Resource resource, String filename, String contentType) {
    }

    public PaymentService(PaymentRepository paymentRepository,
                          BankAccountConfigRepository bankAccountConfigRepository,
                          SubscriptionPlanRepository planRepository,
                          SellerProfileRepository sellerProfileRepository,
                          SubscriptionService subscriptionService,
                          FileStorageService privateFileStorageService,
                          AuditService auditService,
                          NotificationService notificationService,
                          ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.bankAccountConfigRepository = bankAccountConfigRepository;
        this.planRepository = planRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.subscriptionService = subscriptionService;
        this.privateFileStorageService = privateFileStorageService;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    public Optional<BankAccountConfigView> getActiveBankAccount() {
        return bankAccountConfigRepository.findActive().map(this::toBankAccountView);
    }

    public Optional<BankAccountConfigView> getLatestBankAccountForAdmin() {
        return bankAccountConfigRepository.findLatest().map(this::toBankAccountView);
    }

    @Transactional
    public BankAccountConfigView upsertBankAccount(UUID adminId, UpdateBankAccountRequest request) {
        Instant now = Instant.now();
        Optional<BankAccountConfig> existing = bankAccountConfigRepository.findLatest();
        UUID id = existing.map(BankAccountConfig::id).orElseGet(UUID::randomUUID);
        Instant createdAt = existing.map(BankAccountConfig::createdAt).orElse(now);
        BankAccountConfig updated = new BankAccountConfig(
                id,
                request.bankName().trim(),
                request.accountHolderName().trim(),
                request.accountNumber().trim(),
                request.telebirrNumber() == null || request.telebirrNumber().isBlank()
                        ? null : request.telebirrNumber().trim(),
                request.instructions() == null ? null : request.instructions().trim(),
                request.active(),
                adminId,
                createdAt,
                now
        );
        bankAccountConfigRepository.upsert(updated);
        auditService.record(adminId, "BANK_ACCOUNT_CONFIG_UPDATED", "BANK_ACCOUNT_CONFIG", id,
                Map.of("bankName", updated.bankName(), "active", String.valueOf(updated.active())));
        return toBankAccountView(updated);
    }

    @Transactional
    public PaymentView initiatePayment(UUID userId, InitiatePaymentRequest request) {
        SellerProfile seller = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.badRequest("Complete seller onboarding before initiating payment"));
        SubscriptionPlan plan = planRepository.findById(request.planId())
                .filter(SubscriptionPlan::active)
                .orElseThrow(() -> AppException.notFound("Active subscription plan not found"));

        if (plan.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw AppException.badRequest("Starter Free plan does not require bank payment");
        }

        String requestedProvider = (request.paymentProvider() == null || request.paymentProvider().isBlank())
                ? BANK_TRANSFER_PROVIDER
                : request.paymentProvider().trim().toUpperCase();
        if (!BANK_TRANSFER_PROVIDER.equalsIgnoreCase(requestedProvider)) {
            throw AppException.badRequest("Only manual bank transfer (BANK_TRANSFER) is supported", "paymentProvider");
        }

        bankAccountConfigRepository.findActive()
                .orElseThrow(() -> AppException.badRequest(
                        "Bank transfer account details are not currently configured by the administrator"));

        UUID subscriptionId = request.subscriptionId();
        if (subscriptionId == null) {
            SubscriptionView pendingSub = subscriptionService.createSubscription(
                    userId, new CreateSubscriptionRequest(plan.id(), false));
            subscriptionId = pendingSub.id();
        }

        if (paymentRepository.existsActivePendingForSubscription(subscriptionId)) {
            throw AppException.conflict("An active pending payment already exists for this subscription", "subscriptionId");
        }

        return createPendingPaymentRecord(userId, seller.id(), subscriptionId, plan.price(), plan.currency());
    }

    @Transactional
    public PaymentView retryRejectedPayment(UUID userId, UUID rejectedPaymentId) {
        PaymentSummaryRow row = paymentRepository.findById(rejectedPaymentId)
                .orElseThrow(() -> AppException.notFound("Payment record not found"));
        if (!row.ownerUserId().equals(userId)) {
            throw AppException.forbidden("You do not own this payment");
        }
        Payment previous = row.payment();
        if (previous.paymentStatus() != PaymentStatus.REJECTED) {
            throw AppException.badRequest("Only rejected payments can be retried with a new payment attempt");
        }
        if (previous.subscriptionId() == null) {
            throw AppException.badRequest("Rejected payment is not linked to a subscription");
        }
        if (paymentRepository.existsActivePendingForSubscription(previous.subscriptionId())) {
            throw AppException.conflict("An active pending payment attempt already exists for this subscription", "subscriptionId");
        }
        bankAccountConfigRepository.findActive()
                .orElseThrow(() -> AppException.badRequest(
                        "Bank transfer account details are not currently configured by the administrator"));

        return createPendingPaymentRecord(
                userId, previous.sellerId(), previous.subscriptionId(), previous.amount(), previous.currency());
    }

    @Transactional
    public PaymentDetailView submitManualPayment(UUID userId,
                                                 UUID paymentId,
                                                 SubmitManualPaymentRequest request,
                                                 MultipartFile receiptFile) {
        PaymentSummaryRow row = paymentRepository.findById(paymentId)
                .orElseThrow(() -> AppException.notFound("Payment record not found"));
        if (!row.ownerUserId().equals(userId)) {
            throw AppException.forbidden("You do not own this payment");
        }
        Payment payment = row.payment();
        if (payment.paymentStatus() != PaymentStatus.PENDING) {
            throw AppException.badRequest("Payment proof can only be submitted for PENDING payment requests");
        }
        bankAccountConfigRepository.findActive()
                .orElseThrow(() -> AppException.badRequest(
                        "Bank transfer payment method is currently disabled by the administrator"));

        if (receiptFile == null || receiptFile.isEmpty()) {
            throw AppException.badRequest("Bank transfer receipt upload is mandatory", "receipt");
        }
        if (request.submittedAmount().compareTo(payment.amount()) != 0) {
            throw AppException.badRequest(
                    "Submitted amount must exactly match the required plan price of "
                            + payment.currency() + " " + payment.amount().toPlainString(),
                    "submittedAmount");
        }
        Instant now = Instant.now();
        if (request.paymentDate().isAfter(now.plusSeconds(300))) {
            throw AppException.badRequest("Payment date cannot be in the future", "paymentDate");
        }

        String normalizedTxId = request.bankTransactionId().trim();
        if (paymentRepository.existsByBankTransactionId(normalizedTxId)) {
            throw AppException.conflict("This bank transaction ID has already been submitted", "bankTransactionId");
        }

        StoredFile stored = privateFileStorageService.storePaymentReceipt(paymentId, receiptFile);
        int updated = paymentRepository.submitManualDetailsAtomically(
                paymentId,
                request.payerName().trim(),
                request.submittedAmount(),
                request.paymentDate(),
                normalizedTxId,
                stored.privateFileKey(),
                stored.sanitizedFilename(),
                stored.detectedContentType(),
                stored.fileSizeBytes(),
                now
        );
        if (updated == 0) {
            privateFileStorageService.deleteIfExists(stored.privateFileKey());
            throw AppException.conflict("Payment request is no longer in PENDING state", "paymentStatus");
        }

        String payloadJson = objectMapper.writeValueAsString(Map.of(
                "payerName", request.payerName().trim(),
                "bankTransactionId", normalizedTxId,
                "submittedAmount", request.submittedAmount().toPlainString(),
                "receiptFileName", stored.sanitizedFilename()
        ));
        paymentRepository.insertEvent(new PaymentEvent(
                UUID.randomUUID(), paymentId, null, "PAYMENT_SUBMITTED", payloadJson, now, now));
        auditService.record(userId, "PAYMENT_PROOF_SUBMITTED", "PAYMENT", paymentId,
                Map.of("txRef", payment.transactionReference(), "bankTransactionId", normalizedTxId));
        return getPermittedPayment(userId, Set.of(), paymentId);
    }

    @Transactional
    public PaymentDetailView verifyPayment(UUID adminId, UUID paymentId, String notes) {
        PaymentSummaryRow row = paymentRepository.findById(paymentId)
                .orElseThrow(() -> AppException.notFound("Payment record not found"));
        Payment payment = row.payment();
        if (payment.paymentStatus() == PaymentStatus.SUCCESS) {
            throw AppException.conflict("Payment has already been verified and approved", "paymentStatus");
        }
        if (payment.paymentStatus() != PaymentStatus.PENDING_VERIFICATION) {
            throw AppException.badRequest("Only PENDING_VERIFICATION payments can be verified");
        }
        if (payment.bankTransactionId() == null || payment.bankTransactionId().isBlank()
                || payment.receiptStorageKey() == null || payment.receiptStorageKey().isBlank()) {
            throw AppException.badRequest("Payment is missing bank transaction ID or receipt");
        }
        if (payment.submittedAmount() == null || payment.submittedAmount().compareTo(payment.amount()) != 0) {
            throw AppException.badRequest("Submitted amount does not match required plan amount");
        }
        if (payment.subscriptionId() == null) {
            throw AppException.badRequest("Payment is not linked to a subscription");
        }

        Instant now = Instant.now();
        int updated = paymentRepository.markVerifiedAtomically(paymentId, adminId, now);
        if (updated == 0) {
            throw AppException.conflict("Payment could not be verified because its state changed concurrently", "paymentStatus");
        }

        subscriptionService.activateOrExtendPaidSubscription(payment.sellerId(), payment.subscriptionId(), now);

        String safeNote = notes == null ? "" : notes.trim();
        String payloadJson = objectMapper.writeValueAsString(Map.of(
                "verifiedBy", adminId.toString(),
                "bankTransactionId", payment.bankTransactionId(),
                "notes", safeNote
        ));
        paymentRepository.insertEvent(new PaymentEvent(
                UUID.randomUUID(), paymentId, null, "PAYMENT_VERIFIED", payloadJson, now, now));
        auditService.record(adminId, "PAYMENT_MANUALLY_VERIFIED", "PAYMENT", paymentId,
                Map.of("txRef", payment.transactionReference(), "bankTransactionId", payment.bankTransactionId()));
        notificationService.notifySafely(
                row.ownerUserId(),
                NotificationType.PAYMENT_UPDATE,
                "Payment verified and subscription active",
                "Bank payment " + payment.transactionReference() + " was verified and your subscription is now active.",
                Map.of("paymentId", paymentId.toString(), "status", PaymentStatus.SUCCESS.name())
        );

        return getPermittedPayment(adminId, Set.of(AdminPermissionCode.MANAGE_PAYMENTS), paymentId);
    }

    @Transactional
    public PaymentDetailView rejectPayment(UUID adminId, UUID paymentId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw AppException.badRequest("Rejection reason is required", "reason");
        }
        PaymentSummaryRow row = paymentRepository.findById(paymentId)
                .orElseThrow(() -> AppException.notFound("Payment record not found"));
        Payment payment = row.payment();
        if (payment.paymentStatus() == PaymentStatus.SUCCESS) {
            throw AppException.conflict("Approved payments cannot be rejected", "paymentStatus");
        }
        if (payment.paymentStatus() != PaymentStatus.PENDING_VERIFICATION) {
            throw AppException.badRequest("Only PENDING_VERIFICATION payments can be rejected");
        }

        Instant now = Instant.now();
        String trimmedReason = reason.trim();
        int updated = paymentRepository.markRejectedAtomically(paymentId, adminId, trimmedReason, now);
        if (updated == 0) {
            throw AppException.conflict("Payment could not be rejected because its state changed concurrently", "paymentStatus");
        }

        String payloadJson = objectMapper.writeValueAsString(Map.of(
                "rejectedBy", adminId.toString(),
                "reason", trimmedReason
        ));
        paymentRepository.insertEvent(new PaymentEvent(
                UUID.randomUUID(), paymentId, null, "PAYMENT_REJECTED", payloadJson, now, now));
        auditService.record(adminId, "PAYMENT_MANUALLY_REJECTED", "PAYMENT", paymentId,
                Map.of("txRef", payment.transactionReference(), "reason", trimmedReason));
        notificationService.notifySafely(
                row.ownerUserId(),
                NotificationType.PAYMENT_UPDATE,
                "Payment verification rejected",
                "Payment " + payment.transactionReference() + " was rejected: " + trimmedReason,
                Map.of("paymentId", paymentId.toString(), "status", PaymentStatus.REJECTED.name())
        );

        return getPermittedPayment(adminId, Set.of(AdminPermissionCode.MANAGE_PAYMENTS), paymentId);
    }

    public ReceiptDownload loadReceipt(UUID actorId, Set<AdminPermissionCode> permissions, UUID paymentId) {
        PaymentSummaryRow row = paymentRepository.findById(paymentId)
                .orElseThrow(() -> AppException.notFound("Payment record not found"));
        boolean isOwner = row.ownerUserId().equals(actorId);
        boolean isAdmin = permissions != null && permissions.contains(AdminPermissionCode.MANAGE_PAYMENTS);
        if (!isOwner && !isAdmin) {
            throw AppException.forbidden("You are not authorized to access this payment receipt");
        }
        Payment payment = row.payment();
        if (payment.receiptStorageKey() == null || payment.receiptStorageKey().isBlank()) {
            throw AppException.notFound("No receipt has been uploaded for this payment");
        }
        Resource resource = privateFileStorageService.loadAsResource(payment.receiptStorageKey());
        return new ReceiptDownload(
                resource,
                payment.receiptFileName() != null ? payment.receiptFileName() : "receipt",
                payment.receiptContentType() != null ? payment.receiptContentType() : "application/octet-stream"
        );
    }

    public PaymentDetailView getPermittedPayment(UUID actorId, Set<AdminPermissionCode> permissions, UUID paymentId) {
        PaymentSummaryRow row = paymentRepository.findById(paymentId)
                .orElseThrow(() -> AppException.notFound("Payment record not found"));
        boolean isOwner = row.ownerUserId().equals(actorId);
        boolean isAdmin = permissions != null && permissions.contains(AdminPermissionCode.MANAGE_PAYMENTS);
        if (!isOwner && !isAdmin) {
            throw AppException.forbidden("You are not authorized to view this payment record");
        }
        List<PaymentEventView> events = paymentRepository.findEventsByPaymentId(paymentId).stream()
                .map(this::toEventView)
                .toList();
        return new PaymentDetailView(toPaymentView(row), events, getActiveBankAccount().orElse(null));
    }

    public PagedResponse<PaymentView> listMyPayments(UUID userId, int page, int size) {
        SellerProfile seller = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.badRequest("Complete seller onboarding first"));
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        List<PaymentView> items = paymentRepository.findBySellerId(seller.id(), safePage, safeSize)
                .stream()
                .map(this::toPaymentView)
                .toList();
        long total = paymentRepository.countBySellerId(seller.id());
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public PagedResponse<PaymentView> listAllForAdmin(PaymentStatus status, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<PaymentView> items = paymentRepository.findAllForAdmin(status, safePage, safeSize)
                .stream()
                .map(this::toPaymentView)
                .toList();
        long total = paymentRepository.countAllForAdmin(status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public PaymentDetailView processWebhook(String provider, String rawPayload, String signatureHeader) {
        throw AppException.forbidden("Automated payment webhooks are disabled. Manual bank transfer verification is required.");
    }

    public PaymentDetailView dispatchSandboxVerification(UUID userId, UUID paymentId, String outcome) {
        throw AppException.forbidden("Sandbox payment simulation is disabled. Submit a real bank transfer receipt.");
    }

    private PaymentView createPendingPaymentRecord(UUID userId,
                                                   UUID sellerId,
                                                   UUID subscriptionId,
                                                   BigDecimal amount,
                                                   String currency) {
        Instant now = Instant.now();
        UUID paymentId = UUID.randomUUID();
        String txRef = "BN-PAY-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        Payment payment = new Payment(
                paymentId,
                sellerId,
                subscriptionId,
                amount,
                currency,
                BANK_TRANSFER_PROVIDER,
                txRef,
                null,
                PaymentStatus.PENDING,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                now,
                now
        );
        paymentRepository.insert(payment);
        paymentRepository.insertEvent(new PaymentEvent(
                UUID.randomUUID(),
                paymentId,
                null,
                "PAYMENT_INITIATED",
                objectMapper.writeValueAsString(Map.of("txRef", txRef, "provider", BANK_TRANSFER_PROVIDER)),
                now,
                now
        ));
        auditService.record(userId, "PAYMENT_INITIATED", "PAYMENT", paymentId,
                Map.of("txRef", txRef, "amount", amount.toPlainString(), "currency", currency, "provider", BANK_TRANSFER_PROVIDER));
        return toPaymentView(paymentRepository.findById(paymentId).orElseThrow());
    }

    private BankAccountConfigView toBankAccountView(BankAccountConfig c) {
        String telebirr = c.telebirrNumber();
        if ((telebirr == null || telebirr.isBlank()) && c.instructions() != null) {
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("Telebirr\\s*:\\s*([+0-9]+)", java.util.regex.Pattern.CASE_INSENSITIVE)
                    .matcher(c.instructions());
            if (matcher.find()) {
                telebirr = matcher.group(1);
            }
        }
        return new BankAccountConfigView(
                c.id(),
                c.bankName(),
                c.accountHolderName(),
                c.accountNumber(),
                telebirr,
                c.instructions(),
                c.active(),
                c.updatedAt()
        );
    }

    private PaymentView toPaymentView(PaymentSummaryRow row) {
        Payment p = row.payment();
        String sellerName = row.sellerDisplayName() != null && !row.sellerDisplayName().isBlank()
                ? row.sellerDisplayName()
                : row.ownerFullName();
        return new PaymentView(
                p.id(),
                p.sellerId(),
                row.ownerUserId(),
                sellerName,
                p.subscriptionId(),
                p.amount(),
                p.currency(),
                p.paymentProvider(),
                p.transactionReference(),
                p.providerTransactionId(),
                p.paymentStatus(),
                p.payerName(),
                p.submittedAmount(),
                p.paymentDate(),
                p.bankTransactionId(),
                p.receiptFileName(),
                p.receiptContentType(),
                p.receiptSizeBytes(),
                p.submittedAt(),
                p.verifiedBy(),
                row.verifiedByName(),
                p.verifiedAt(),
                p.rejectionReason(),
                p.paidAt(),
                p.createdAt(),
                p.updatedAt()
        );
    }

    private PaymentEventView toEventView(PaymentEvent e) {
        return new PaymentEventView(
                e.id(),
                e.paymentId(),
                e.providerEventId(),
                e.eventType(),
                e.processedAt(),
                e.createdAt()
        );
    }
}
