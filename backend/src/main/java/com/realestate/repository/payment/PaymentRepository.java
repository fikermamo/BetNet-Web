package com.realestate.repository.payment;

import com.realestate.domain.entity.Payment;
import com.realestate.domain.entity.PaymentEvent;
import com.realestate.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository {

    record PaymentSummaryRow(
            Payment payment,
            String sellerDisplayName,
            String ownerFullName,
            UUID ownerUserId,
            String verifiedByName
    ) {
    }

    void insert(Payment payment);

    Optional<PaymentSummaryRow> findById(UUID paymentId);

    Optional<PaymentSummaryRow> findByTransactionReference(String transactionReference);

    boolean existsByBankTransactionId(String normalizedBankTxId);

    boolean existsActivePendingForSubscription(UUID subscriptionId);

    int submitManualDetailsAtomically(UUID paymentId,
                                      String payerName,
                                      BigDecimal submittedAmount,
                                      Instant paymentDate,
                                      String bankTransactionId,
                                      String receiptStorageKey,
                                      String receiptFileName,
                                      String receiptContentType,
                                      long receiptSizeBytes,
                                      Instant now);

    int markVerifiedAtomically(UUID paymentId, UUID adminId, Instant now);

    int markRejectedAtomically(UUID paymentId, UUID adminId, String reason, Instant now);

    void markStatus(UUID paymentId, PaymentStatus status, String providerTransactionId, Instant paidAt);

    boolean existsEventByProviderEventId(String providerEventId);

    void insertEvent(PaymentEvent event);

    List<PaymentEvent> findEventsByPaymentId(UUID paymentId);

    List<PaymentSummaryRow> findBySellerId(UUID sellerId, int page, int size);

    long countBySellerId(UUID sellerId);

    List<PaymentSummaryRow> findAllForAdmin(PaymentStatus status, int page, int size);

    long countAllForAdmin(PaymentStatus status);

    BigDecimal sumConfirmedRevenue();
}
