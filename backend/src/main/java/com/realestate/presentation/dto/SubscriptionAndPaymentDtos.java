package com.realestate.presentation.dto;

import com.realestate.domain.enums.BillingInterval;
import com.realestate.domain.enums.PaymentStatus;
import com.realestate.domain.enums.SubscriptionStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SubscriptionAndPaymentDtos {

    private SubscriptionAndPaymentDtos() {
    }

    public record PlanView(
            UUID id,
            String name,
            String description,
            BigDecimal price,
            String currency,
            BillingInterval billingInterval,
            int maxActiveListings,
            List<String> features,
            boolean active
    ) {
    }

    public record CreateOrUpdatePlanRequest(
            @NotBlank(message = "Plan name is required")
            @Size(max = 100)
            String name,
            @Size(max = 1000)
            String description,
            @NotNull(message = "Price is required")
            @DecimalMin(value = "0.00", message = "Price cannot be negative")
            BigDecimal price,
            @Size(min = 3, max = 3)
            String currency,
            @NotNull(message = "Billing interval is required")
            BillingInterval billingInterval,
            @Min(value = 0, message = "Max active listings cannot be negative")
            int maxActiveListings,
            List<String> features,
            boolean active
    ) {
    }

    public record CreateSubscriptionRequest(
            @NotNull(message = "Subscription plan ID is required")
            UUID planId,
            boolean autoRenew
    ) {
    }

    public record SubscriptionView(
            UUID id,
            UUID sellerId,
            UUID ownerUserId,
            String sellerName,
            UUID planId,
            String planName,
            BigDecimal planPrice,
            String planCurrency,
            BillingInterval billingInterval,
            int maxActiveListings,
            SubscriptionStatus subscriptionStatus,
            Instant startDate,
            Instant endDate,
            Instant gracePeriodEnd,
            boolean autoRenew,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record BankAccountConfigView(
            UUID id,
            String bankName,
            String accountHolderName,
            String accountNumber,
            String telebirrNumber,
            String instructions,
            boolean active,
            Instant updatedAt
    ) {
    }

    public record UpdateBankAccountRequest(
            @NotBlank(message = "Bank name is required")
            @Size(max = 120)
            String bankName,
            @NotBlank(message = "Account holder name is required")
            @Size(max = 150)
            String accountHolderName,
            @NotBlank(message = "Account number is required")
            @Size(max = 80)
            String accountNumber,
            @Size(max = 40)
            String telebirrNumber,
            @Size(max = 2000)
            String instructions,
            boolean active
    ) {
    }

    public record InitiatePaymentRequest(
            @NotNull(message = "Plan ID is required")
            UUID planId,
            UUID subscriptionId,
            String paymentProvider
    ) {
    }

    public record SubmitManualPaymentRequest(
            @NotBlank(message = "Payer name is required")
            @Size(max = 150)
            String payerName,
            @NotBlank(message = "Bank transaction ID is required")
            @Size(max = 150)
            String bankTransactionId,
            @NotNull(message = "Submitted amount is required")
            @DecimalMin(value = "0.01", message = "Submitted amount must be positive")
            BigDecimal submittedAmount,
            @NotNull(message = "Payment date is required")
            Instant paymentDate
    ) {
    }

    public record AdminVerifyPaymentRequest(
            @Size(max = 1000)
            String notes
    ) {
    }

    public record AdminRejectPaymentRequest(
            @NotBlank(message = "Rejection reason is required")
            @Size(max = 1000)
            String reason
    ) {
    }

    public record PaymentView(
            UUID id,
            UUID sellerId,
            UUID ownerUserId,
            String sellerName,
            UUID subscriptionId,
            BigDecimal amount,
            String currency,
            String paymentProvider,
            String transactionReference,
            String providerTransactionId,
            PaymentStatus paymentStatus,
            String payerName,
            BigDecimal submittedAmount,
            Instant paymentDate,
            String bankTransactionId,
            String receiptFileName,
            String receiptContentType,
            Long receiptSizeBytes,
            Instant submittedAt,
            UUID verifiedBy,
            String verifiedByName,
            Instant verifiedAt,
            String rejectionReason,
            Instant paidAt,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record PaymentEventView(
            UUID id,
            UUID paymentId,
            String providerEventId,
            String eventType,
            Instant processedAt,
            Instant createdAt
    ) {
    }

    public record PaymentDetailView(
            PaymentView payment,
            List<PaymentEventView> events,
            BankAccountConfigView bankAccount
    ) {
    }

    public record WebhookEventPayload(
            @NotBlank String eventId,
            @NotBlank String eventType,
            @NotBlank String transactionReference,
            String providerTransactionId,
            @NotNull BigDecimal amount,
            @NotBlank String currency,
            @NotBlank String outcome
    ) {
    }
}
