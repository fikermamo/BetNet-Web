package com.realestate.service.subscription;

import com.realestate.config.AppProperties;
import com.realestate.domain.entity.BankAccountConfig;
import com.realestate.domain.entity.Payment;
import com.realestate.domain.entity.Subscription;
import com.realestate.domain.entity.SubscriptionPlan;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.BillingInterval;
import com.realestate.domain.enums.PaymentStatus;
import com.realestate.domain.enums.SubscriptionStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentDetailView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubmitManualPaymentRequest;
import com.realestate.repository.payment.BankAccountConfigRepository;
import com.realestate.repository.payment.PaymentRepository;
import com.realestate.repository.payment.PaymentRepository.PaymentSummaryRow;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.subscription.SubscriptionPlanRepository;
import com.realestate.repository.subscription.SubscriptionRepository;
import com.realestate.repository.subscription.SubscriptionRepository.SubscriptionDetailRow;
import com.realestate.service.administration.AuditService;
import com.realestate.service.engagement.NotificationService;
import com.realestate.service.payment.PaymentService;
import com.realestate.service.property.SubscriptionEligibilityPort.EligibilityResult;
import com.realestate.service.seller.FileStorageService;
import com.realestate.service.seller.FileStorageService.StoredFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionAndPaymentServiceTest {

    @Mock private SubscriptionPlanRepository planRepository;
    @Mock private SubscriptionRepository subscriptionRepository;
    @Mock private SellerProfileRepository sellerProfileRepository;
    @Mock private PropertyRepository propertyRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private BankAccountConfigRepository bankAccountConfigRepository;
    @Mock private FileStorageService privateFileStorageService;
    @Mock private AuditService auditService;
    @Mock private NotificationService notificationService;

    private AppProperties appProperties;
    private ObjectMapper objectMapper;
    private SubscriptionService subscriptionService;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        objectMapper = new ObjectMapper();
        subscriptionService = new SubscriptionService(
                planRepository, subscriptionRepository, sellerProfileRepository,
                propertyRepository, auditService, notificationService, appProperties, objectMapper);
        paymentService = new PaymentService(
                paymentRepository, bankAccountConfigRepository, planRepository, sellerProfileRepository,
                subscriptionService, privateFileStorageService, auditService, notificationService, objectMapper);
    }

    @Test
    void gracePeriodBlocksNewPublishingAndExpiredGraceHidesExcessListings() {
        UUID sellerId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        UUID subId = UUID.randomUUID();
        Instant now = Instant.now();

        Subscription graceSub = new Subscription(
                subId, sellerId, planId, SubscriptionStatus.GRACE_PERIOD,
                now.minus(Duration.ofDays(32)), now.minus(Duration.ofDays(2)),
                now.plus(Duration.ofDays(5)), false, now, now);
        SubscriptionDetailRow graceRow = new SubscriptionDetailRow(
                graceSub, "Growth Monthly", new BigDecimal("1500.00"), "ETB",
                BillingInterval.MONTHLY, 10, "Seller Co", "Seller Owner", ownerUserId);

        when(subscriptionRepository.findActivePastEndDate(any())).thenReturn(List.of());
        when(subscriptionRepository.findGracePastEnd(any())).thenReturn(List.of());
        when(subscriptionRepository.findCurrentEffectiveBySellerId(sellerId)).thenReturn(Optional.of(graceRow));

        EligibilityResult result = subscriptionService.checkPublishEligibility(sellerId, 2);
        assertThat(result.eligible()).isFalse();
        assertThat(result.reason()).contains("grace period");

        SubscriptionPlan freePlan = new SubscriptionPlan(
                UUID.randomUUID(), "Starter Free", "Free", BigDecimal.ZERO, "ETB",
                BillingInterval.FREE, 1, "[]", true, now, now);
        Subscription pastGraceSub = new Subscription(
                subId, sellerId, planId, SubscriptionStatus.GRACE_PERIOD,
                now.minus(Duration.ofDays(40)), now.minus(Duration.ofDays(10)),
                now.minus(Duration.ofDays(3)), false, now, now);
        SubscriptionDetailRow pastGraceRow = new SubscriptionDetailRow(
                pastGraceSub, "Growth Monthly", new BigDecimal("1500.00"), "ETB",
                BillingInterval.MONTHLY, 10, "Seller Co", "Seller Owner", ownerUserId);

        when(subscriptionRepository.findGracePastEnd(any())).thenReturn(List.of(pastGraceRow));
        when(planRepository.findDefaultFreePlan()).thenReturn(Optional.of(freePlan));
        when(propertyRepository.hideExcessPublishedListings(eq(sellerId), eq(1), any())).thenReturn(2);

        subscriptionService.processSellerExpiryTransitions(sellerId, now);

        verify(subscriptionRepository).updateState(
                eq(subId), eq(SubscriptionStatus.EXPIRED), any(), any(), any(), eq(false), any());
        verify(propertyRepository).hideExcessPublishedListings(eq(sellerId), eq(1), any());
    }

    @Test
    void manualPaymentRequiresReceiptExactAmountAndUniqueTransactionId() {
        UUID sellerId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID subId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Instant now = Instant.now();

        Payment pending = new Payment(
                paymentId, sellerId, subId, new BigDecimal("1500.00"), "ETB",
                "BANK_TRANSFER", "BN-PAY-001", null, PaymentStatus.PENDING,
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, now, now);
        PaymentSummaryRow row = new PaymentSummaryRow(pending, "Seller", "Seller", ownerId, null);
        BankAccountConfig activeBank = new BankAccountConfig(
                UUID.randomUUID(), "Bank", "Bet Net", "10001", "251900000000", "Instructions", true, ownerId, now, now);

        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(row));
        when(bankAccountConfigRepository.findActive()).thenReturn(Optional.of(activeBank));

        // Mandatory receipt validation
        assertThatThrownBy(() -> paymentService.submitManualPayment(
                ownerId, paymentId,
                new SubmitManualPaymentRequest("Abebe", "FT-100", new BigDecimal("1500.00"), now),
                new MockMultipartFile("receipt", "", "application/pdf", new byte[0])))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("receipt");

        // Incorrect amount validation
        MockMultipartFile validReceipt = new MockMultipartFile(
                "receipt", "receipt.pdf", "application/pdf", "%PDF-1.5\nvalid".getBytes());
        assertThatThrownBy(() -> paymentService.submitManualPayment(
                ownerId, paymentId,
                new SubmitManualPaymentRequest("Abebe", "FT-100", new BigDecimal("1200.00"), now),
                validReceipt))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("exact");

        // Duplicate bank transaction ID validation
        when(paymentRepository.existsByBankTransactionId("FT-100")).thenReturn(true);
        assertThatThrownBy(() -> paymentService.submitManualPayment(
                ownerId, paymentId,
                new SubmitManualPaymentRequest("Abebe", "FT-100", new BigDecimal("1500.00"), now),
                validReceipt))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);

        // Unauthorized seller access
        UUID intruderId = UUID.randomUUID();
        assertThatThrownBy(() -> paymentService.loadReceipt(intruderId, Set.of(), paymentId))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminVerifyActivatesSubscriptionAndRejectPreservesRecordForRetry() {
        UUID sellerId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        UUID subId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Instant now = Instant.now();

        Payment submitted = new Payment(
                paymentId, sellerId, subId, new BigDecimal("1500.00"), "ETB",
                "BANK_TRANSFER", "BN-PAY-002", "FT-200", PaymentStatus.PENDING_VERIFICATION,
                "Abebe", new BigDecimal("1500.00"), now, "FT-200",
                "payment-receipts/" + paymentId + "/r.pdf", "r.pdf", "application/pdf", 120L,
                now, null, null, null, null, now, now);
        PaymentSummaryRow submittedRow = new PaymentSummaryRow(submitted, "Seller", "Seller", ownerId, null);

        Subscription pendingSub = new Subscription(
                subId, sellerId, planId, SubscriptionStatus.PENDING, null, null, null, false, now, now);
        SubscriptionDetailRow subRow = new SubscriptionDetailRow(
                pendingSub, "Growth Monthly", new BigDecimal("1500.00"), "ETB",
                BillingInterval.MONTHLY, 10, "Seller", "Seller", ownerId);
        SubscriptionPlan plan = new SubscriptionPlan(
                planId, "Growth Monthly", "Paid", new BigDecimal("1500.00"), "ETB",
                BillingInterval.MONTHLY, 10, "[]", true, now, now);

        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(submittedRow));
        when(paymentRepository.markVerifiedAtomically(eq(paymentId), eq(adminId), any())).thenReturn(1);
        when(subscriptionRepository.findById(subId)).thenReturn(Optional.of(subRow));
        when(planRepository.findById(planId)).thenReturn(Optional.of(plan));
        when(paymentRepository.findEventsByPaymentId(paymentId)).thenReturn(List.of());
        when(bankAccountConfigRepository.findActive()).thenReturn(Optional.empty());

        PaymentDetailView verified = paymentService.verifyPayment(adminId, paymentId, "Matched bank statement");
        assertThat(verified.payment().transactionReference()).isEqualTo("BN-PAY-002");
        verify(subscriptionRepository).updateState(
                eq(subId), eq(SubscriptionStatus.ACTIVE), any(), any(), any(), eq(false), any());

        // Reject requires reason and preserves rejected record for retry
        assertThatThrownBy(() -> paymentService.rejectPayment(adminId, paymentId, " "))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("reason");

        Payment rejected = new Payment(
                paymentId, sellerId, subId, new BigDecimal("1500.00"), "ETB",
                "BANK_TRANSFER", "BN-PAY-002", "FT-200", PaymentStatus.REJECTED,
                "Abebe", new BigDecimal("1500.00"), now, "FT-200",
                "payment-receipts/" + paymentId + "/r.pdf", "r.pdf", "application/pdf", 120L,
                now, adminId, now, "Amount mismatch on bank statement", null, now, now);
        PaymentSummaryRow rejectedRow = new PaymentSummaryRow(rejected, "Seller", "Seller", ownerId, "Admin");
        BankAccountConfig activeBank = new BankAccountConfig(
                UUID.randomUUID(), "Bank", "Bet Net", "10001", "251900000000", "Instructions", true, adminId, now, now);

        when(paymentRepository.existsActivePendingForSubscription(subId)).thenReturn(false);
        when(bankAccountConfigRepository.findActive()).thenReturn(Optional.of(activeBank));
        when(paymentRepository.findById(any())).thenReturn(Optional.of(rejectedRow));

        PaymentView retry = paymentService.retryRejectedPayment(ownerId, paymentId);
        assertThat(retry).isNotNull();
        verify(paymentRepository).insert(any(Payment.class));

        // Sandbox & webhook disabled
        assertThatThrownBy(() -> paymentService.dispatchSandboxVerification(ownerId, paymentId, "SUCCESS"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThatThrownBy(() -> paymentService.processWebhook("SANDBOX_TEST", "{}", "sig"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void submitManualPaymentSucceedsWithValidReceipt() {
        UUID sellerId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID subId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Instant now = Instant.now();

        Payment pending = new Payment(
                paymentId, sellerId, subId, new BigDecimal("1500.00"), "ETB",
                "BANK_TRANSFER", "BN-PAY-003", null, PaymentStatus.PENDING,
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, now, now);
        PaymentSummaryRow row = new PaymentSummaryRow(pending, "Seller", "Seller", ownerId, null);
        BankAccountConfig activeBank = new BankAccountConfig(
                UUID.randomUUID(), "Bank", "Bet Net", "10001", "251900000000", "Instructions", true, ownerId, now, now);
        MockMultipartFile validReceipt = new MockMultipartFile(
                "receipt", "receipt.pdf", "application/pdf", "%PDF-1.5\nvalid".getBytes());

        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(row));
        when(bankAccountConfigRepository.findActive()).thenReturn(Optional.of(activeBank));
        when(paymentRepository.existsByBankTransactionId("FT-300")).thenReturn(false);
        when(privateFileStorageService.storePaymentReceipt(paymentId, validReceipt))
                .thenReturn(new StoredFile("payment-receipts/" + paymentId + "/u.pdf", "receipt.pdf", "application/pdf", 14L));
        when(paymentRepository.submitManualDetailsAtomically(
                eq(paymentId), eq("Abebe"), eq(new BigDecimal("1500.00")), any(), eq("FT-300"),
                any(), eq("receipt.pdf"), eq("application/pdf"), anyLong(), any())).thenReturn(1);
        when(paymentRepository.findEventsByPaymentId(paymentId)).thenReturn(List.of());

        PaymentDetailView detail = paymentService.submitManualPayment(
                ownerId, paymentId,
                new SubmitManualPaymentRequest("Abebe", "FT-300", new BigDecimal("1500.00"), now),
                validReceipt);
        assertThat(detail.payment().transactionReference()).isEqualTo("BN-PAY-003");
        verify(paymentRepository).insertEvent(any());
    }
}
