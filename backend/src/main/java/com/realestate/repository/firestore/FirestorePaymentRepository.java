package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.realestate.domain.entity.Payment;
import com.realestate.domain.entity.PaymentEvent;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.PaymentStatus;
import com.realestate.repository.payment.PaymentRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.user.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestorePaymentRepository implements PaymentRepository {

    private static final String COLLECTION = "payments";
    private static final String EVENTS_COLLECTION = "payment_events";
    private static final String UNIQUE_BANK_TX = "unique_bank_tx";
    private static final String UNIQUE_EVENTS = "unique_payment_events";

    private final Firestore firestore;
    private final SellerProfileRepository sellerProfileRepository;
    private final UserRepository userRepository;

    public FirestorePaymentRepository(Firestore firestore,
                                      SellerProfileRepository sellerProfileRepository,
                                      UserRepository userRepository) {
        this.firestore = firestore;
        this.sellerProfileRepository = sellerProfileRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void insert(Payment payment) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", payment.id().toString());
        data.put("sellerId", payment.sellerId().toString());
        data.put("subscriptionId", FirestoreSupport.uuidToString(payment.subscriptionId()));
        data.put("amount", FirestoreSupport.decimalToString(payment.amount()));
        data.put("amountNum", FirestoreSupport.decimalToDouble(payment.amount()));
        data.put("currency", payment.currency());
        data.put("paymentProvider", payment.paymentProvider());
        data.put("transactionReference", payment.transactionReference());
        data.put("providerTransactionId", payment.providerTransactionId());
        data.put("paymentStatus", payment.paymentStatus().name());
        data.put("payerName", payment.payerName());
        data.put("submittedAmount", FirestoreSupport.decimalToString(payment.submittedAmount()));
        data.put("paymentDate", FirestoreSupport.toTimestamp(payment.paymentDate()));
        data.put("bankTransactionId", payment.bankTransactionId());
        data.put("bankTransactionIdUpper", payment.bankTransactionId() == null ? null
                : payment.bankTransactionId().trim().toUpperCase(Locale.ROOT));
        data.put("receiptStorageKey", payment.receiptStorageKey());
        data.put("receiptFileName", payment.receiptFileName());
        data.put("receiptContentType", payment.receiptContentType());
        data.put("receiptSizeBytes", payment.receiptSizeBytes());
        data.put("submittedAt", FirestoreSupport.toTimestamp(payment.submittedAt()));
        data.put("verifiedBy", FirestoreSupport.uuidToString(payment.verifiedBy()));
        data.put("verifiedAt", FirestoreSupport.toTimestamp(payment.verifiedAt()));
        data.put("rejectionReason", payment.rejectionReason());
        data.put("paidAt", FirestoreSupport.toTimestamp(payment.paidAt()));
        data.put("createdAt", FirestoreSupport.toTimestamp(payment.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(payment.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(payment.id().toString()).set(data));
    }

    @Override
    public Optional<PaymentSummaryRow> findById(UUID paymentId) {
        DocumentSnapshot doc = FirestoreSupport.await(
                firestore.collection(COLLECTION).document(paymentId.toString()).get());
        return doc.exists() ? Optional.of(toSummary(map(doc))) : Optional.empty();
    }

    @Override
    public Optional<PaymentSummaryRow> findByTransactionReference(String transactionReference) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION)
                                .whereEqualTo("transactionReference", transactionReference)
                                .limit(1))
                .stream()
                .findFirst()
                .map(d -> toSummary(map(d)));
    }

    @Override
    public boolean existsByBankTransactionId(String normalizedBankTxId) {
        if (normalizedBankTxId == null || normalizedBankTxId.isBlank()) {
            return false;
        }
        String key = normalizedBankTxId.trim().toUpperCase(Locale.ROOT);
        return FirestoreSupport.await(firestore.collection(UNIQUE_BANK_TX).document(key).get()).exists();
    }

    @Override
    public boolean existsActivePendingForSubscription(UUID subscriptionId) {
        if (subscriptionId == null) {
            return false;
        }
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("subscriptionId", subscriptionId.toString()))
                .stream()
                .map(this::map)
                .anyMatch(p -> p.paymentStatus() == PaymentStatus.PENDING
                        || p.paymentStatus() == PaymentStatus.PENDING_VERIFICATION);
    }

    @Override
    public int submitManualDetailsAtomically(UUID paymentId,
                                             String payerName,
                                             BigDecimal submittedAmount,
                                             Instant paymentDate,
                                             String bankTransactionId,
                                             String receiptStorageKey,
                                             String receiptFileName,
                                             String receiptContentType,
                                             long receiptSizeBytes,
                                             Instant now) {
        String bankTxUpper = bankTransactionId.trim().toUpperCase(Locale.ROOT);
        return FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentReference payRef = firestore.collection(COLLECTION).document(paymentId.toString());
            DocumentSnapshot payDoc = FirestoreSupport.await(tx.get(payRef));
            if (!payDoc.exists() || !PaymentStatus.PENDING.name().equals(payDoc.getString("paymentStatus"))) {
                return 0;
            }
            DocumentReference txGuard = firestore.collection(UNIQUE_BANK_TX).document(bankTxUpper);
            if (FirestoreSupport.await(tx.get(txGuard)).exists()) {
                throw new IllegalStateException("Duplicate bankTransactionId: " + bankTxUpper);
            }

            Map<String, Object> updates = new HashMap<>();
            updates.put("paymentStatus", PaymentStatus.PENDING_VERIFICATION.name());
            updates.put("payerName", payerName);
            updates.put("submittedAmount", FirestoreSupport.decimalToString(submittedAmount));
            updates.put("paymentDate", FirestoreSupport.toTimestamp(paymentDate));
            updates.put("bankTransactionId", bankTransactionId);
            updates.put("bankTransactionIdUpper", bankTxUpper);
            updates.put("providerTransactionId", bankTransactionId);
            updates.put("receiptStorageKey", receiptStorageKey);
            updates.put("receiptFileName", receiptFileName);
            updates.put("receiptContentType", receiptContentType);
            updates.put("receiptSizeBytes", receiptSizeBytes);
            updates.put("submittedAt", FirestoreSupport.toTimestamp(now));
            updates.put("updatedAt", FirestoreSupport.toTimestamp(now));

            tx.set(txGuard, Map.of("paymentId", paymentId.toString()));
            tx.update(payRef, updates);
            return 1;
        });
    }

    @Override
    public int markVerifiedAtomically(UUID paymentId, UUID adminId, Instant now) {
        return FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentReference ref = firestore.collection(COLLECTION).document(paymentId.toString());
            DocumentSnapshot doc = FirestoreSupport.await(tx.get(ref));
            if (!doc.exists() || !PaymentStatus.PENDING_VERIFICATION.name().equals(doc.getString("paymentStatus"))) {
                return 0;
            }
            tx.update(ref, Map.of(
                    "paymentStatus", PaymentStatus.SUCCESS.name(),
                    "verifiedBy", adminId.toString(),
                    "verifiedAt", FirestoreSupport.toTimestamp(now),
                    "paidAt", FirestoreSupport.toTimestamp(now),
                    "updatedAt", FirestoreSupport.toTimestamp(now)));
            return 1;
        });
    }

    @Override
    public int markRejectedAtomically(UUID paymentId, UUID adminId, String reason, Instant now) {
        return FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentReference ref = firestore.collection(COLLECTION).document(paymentId.toString());
            DocumentSnapshot doc = FirestoreSupport.await(tx.get(ref));
            if (!doc.exists() || !PaymentStatus.PENDING_VERIFICATION.name().equals(doc.getString("paymentStatus"))) {
                return 0;
            }
            Map<String, Object> updates = new HashMap<>();
            updates.put("paymentStatus", PaymentStatus.REJECTED.name());
            updates.put("verifiedBy", adminId.toString());
            updates.put("verifiedAt", FirestoreSupport.toTimestamp(now));
            updates.put("rejectionReason", reason);
            updates.put("updatedAt", FirestoreSupport.toTimestamp(now));
            tx.update(ref, updates);
            return 1;
        });
    }

    @Override
    public void markStatus(UUID paymentId, PaymentStatus status, String providerTransactionId, Instant paidAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(paymentId.toString());
        FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentSnapshot doc = FirestoreSupport.await(tx.get(ref));
            if (!doc.exists()) {
                return null;
            }
            Map<String, Object> updates = new HashMap<>();
            updates.put("paymentStatus", status.name());
            if (providerTransactionId != null) {
                updates.put("providerTransactionId", providerTransactionId);
            }
            if (paidAt != null) {
                updates.put("paidAt", FirestoreSupport.toTimestamp(paidAt));
            }
            updates.put("updatedAt", FirestoreSupport.toTimestamp(Instant.now()));
            tx.update(ref, updates);
            return null;
        });
    }

    @Override
    public boolean existsEventByProviderEventId(String providerEventId) {
        if (providerEventId == null || providerEventId.isBlank()) {
            return false;
        }
        return FirestoreSupport.await(
                firestore.collection(UNIQUE_EVENTS).document(providerEventId).get()).exists();
    }

    @Override
    public void insertEvent(PaymentEvent event) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", event.id().toString());
        data.put("paymentId", event.paymentId().toString());
        data.put("providerEventId", event.providerEventId());
        data.put("eventType", event.eventType());
        data.put("eventPayloadJson", event.eventPayloadJson());
        data.put("processedAt", FirestoreSupport.toTimestamp(event.processedAt()));
        data.put("createdAt", FirestoreSupport.toTimestamp(event.createdAt()));
        FirestoreSupport.await(firestore.collection(EVENTS_COLLECTION).document(event.id().toString()).set(data));
        if (event.providerEventId() != null && !event.providerEventId().isBlank()) {
            FirestoreSupport.await(firestore.collection(UNIQUE_EVENTS)
                    .document(event.providerEventId())
                    .set(Map.of("eventId", event.id().toString())));
        }
    }

    @Override
    public List<PaymentEvent> findEventsByPaymentId(UUID paymentId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(EVENTS_COLLECTION).whereEqualTo("paymentId", paymentId.toString()))
                .stream()
                .map(this::mapEvent)
                .sorted(Comparator.comparing(PaymentEvent::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public List<PaymentSummaryRow> findBySellerId(UUID sellerId, int page, int size) {
        List<PaymentSummaryRow> all = FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString()))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(Payment::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countBySellerId(UUID sellerId) {
        return FirestoreSupport.await(
                firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString()).count().get()).getCount();
    }

    @Override
    public List<PaymentSummaryRow> findAllForAdmin(PaymentStatus status, int page, int size) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("paymentStatus", status.name());
        }
        List<PaymentSummaryRow> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(Payment::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countAllForAdmin(PaymentStatus status) {
        Query query = firestore.collection(COLLECTION);
        if (status != null) {
            query = query.whereEqualTo("paymentStatus", status.name());
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    @Override
    public BigDecimal sumConfirmedRevenue() {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("paymentStatus", PaymentStatus.SUCCESS.name()))
                .stream()
                .map(d -> FirestoreSupport.getBigDecimal(d, "amount"))
                .filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private PaymentSummaryRow toSummary(Payment payment) {
        Optional<SellerProfile> seller = sellerProfileRepository.findById(payment.sellerId());
        UUID ownerUserId = seller.map(SellerProfile::userId).orElse(null);
        String ownerFullName = ownerUserId == null ? "Unknown"
                : userRepository.findById(ownerUserId).map(User::fullName).orElse("Unknown");
        String verifiedByName = payment.verifiedBy() == null ? null
                : userRepository.findById(payment.verifiedBy()).map(User::fullName).orElse(null);
        return new PaymentSummaryRow(
                payment,
                seller.map(SellerProfile::displayName).orElse(null),
                ownerFullName,
                ownerUserId,
                verifiedByName
        );
    }

    private Payment map(DocumentSnapshot doc) {
        return new Payment(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "sellerId"),
                FirestoreSupport.getUuid(doc, "subscriptionId"),
                FirestoreSupport.getBigDecimal(doc, "amount"),
                doc.getString("currency"),
                doc.getString("paymentProvider"),
                doc.getString("transactionReference"),
                doc.getString("providerTransactionId"),
                PaymentStatus.valueOf(doc.getString("paymentStatus")),
                doc.getString("payerName"),
                FirestoreSupport.getBigDecimal(doc, "submittedAmount"),
                FirestoreSupport.getInstant(doc, "paymentDate"),
                doc.getString("bankTransactionId"),
                doc.getString("receiptStorageKey"),
                doc.getString("receiptFileName"),
                doc.getString("receiptContentType"),
                doc.getLong("receiptSizeBytes"),
                FirestoreSupport.getInstant(doc, "submittedAt"),
                FirestoreSupport.getUuid(doc, "verifiedBy"),
                FirestoreSupport.getInstant(doc, "verifiedAt"),
                doc.getString("rejectionReason"),
                FirestoreSupport.getInstant(doc, "paidAt"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }

    private PaymentEvent mapEvent(DocumentSnapshot doc) {
        return new PaymentEvent(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "paymentId"),
                doc.getString("providerEventId"),
                doc.getString("eventType"),
                doc.getString("eventPayloadJson"),
                FirestoreSupport.getInstant(doc, "processedAt"),
                FirestoreSupport.getInstant(doc, "createdAt")
        );
    }
}
