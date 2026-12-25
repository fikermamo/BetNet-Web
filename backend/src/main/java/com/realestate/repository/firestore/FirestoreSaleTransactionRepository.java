package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.entity.CommissionPayment;
import com.realestate.domain.entity.PurchaseRequest;
import com.realestate.domain.entity.SaleTransaction;
import com.realestate.domain.entity.TransactionDispute;
import com.realestate.domain.entity.TransactionDocument;
import com.realestate.domain.entity.TransactionEvent;
import com.realestate.repository.sale.SaleTransactionRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreSaleTransactionRepository implements SaleTransactionRepository {

    private static final String PURCHASE_REQUESTS = "purchase_requests";
    private static final String SALE_TRANSACTIONS = "sale_transactions";
    private static final String TRANSACTION_EVENTS = "transaction_events";
    private static final String CONFIG_COLLECTION = "platform_config";
    private static final String COMMISSION_DOC = "sale_commission";

    private final Firestore firestore;

    public FirestoreSaleTransactionRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void savePurchaseRequest(PurchaseRequest request) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", request.id().toString());
        data.put("propertyId", request.propertyId().toString());
        data.put("propertyTitle", request.propertyTitle());
        data.put("buyerId", request.buyerId().toString());
        data.put("buyerName", request.buyerName());
        data.put("sellerId", request.sellerId().toString());
        data.put("sellerName", request.sellerName());
        data.put("offeredPrice", toDecimal(request.offeredPrice()));
        data.put("conditions", request.conditions());
        data.put("status", request.status());
        data.put("sellerNote", request.sellerNote());
        data.put("createdAt", FirestoreSupport.toTimestamp(request.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(request.updatedAt()));
        FirestoreSupport.await(firestore.collection(PURCHASE_REQUESTS).document(request.id().toString()).set(data));
    }

    @Override
    public Optional<PurchaseRequest> findPurchaseRequestById(UUID id) {
        DocumentSnapshot snap = FirestoreSupport.await(
                firestore.collection(PURCHASE_REQUESTS).document(id.toString()).get());
        return snap.exists() ? Optional.of(toPurchaseRequest(snap)) : Optional.empty();
    }

    @Override
    public List<PurchaseRequest> findPurchaseRequestsByBuyer(UUID buyerId) {
        return FirestoreSupport.await(
                        firestore.collection(PURCHASE_REQUESTS).whereEqualTo("buyerId", buyerId.toString()).get())
                .getDocuments().stream()
                .map(this::toPurchaseRequest)
                .sorted(Comparator.comparing(PurchaseRequest::createdAt).reversed())
                .toList();
    }

    @Override
    public List<PurchaseRequest> findPurchaseRequestsBySeller(UUID sellerId) {
        return FirestoreSupport.await(
                        firestore.collection(PURCHASE_REQUESTS).whereEqualTo("sellerId", sellerId.toString()).get())
                .getDocuments().stream()
                .map(this::toPurchaseRequest)
                .sorted(Comparator.comparing(PurchaseRequest::createdAt).reversed())
                .toList();
    }

    @Override
    public void saveTransaction(SaleTransaction tx) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", tx.id().toString());
        data.put("purchaseRequestId", tx.purchaseRequestId().toString());
        data.put("propertyId", tx.propertyId().toString());
        data.put("propertyTitle", tx.propertyTitle());
        data.put("buyerId", tx.buyerId().toString());
        data.put("buyerName", tx.buyerName());
        data.put("sellerId", tx.sellerId().toString());
        data.put("sellerName", tx.sellerName());
        data.put("salePrice", toDecimal(tx.salePrice()));
        data.put("commissionRate", toDecimal(tx.commissionRate()));
        data.put("commissionAmount", toDecimal(tx.commissionAmount()));
        data.put("estimatedSellerProceeds", toDecimal(tx.estimatedSellerProceeds()));
        data.put("settledAmount", toDecimal(tx.settledAmount()));
        data.put("paymentStatus", tx.paymentStatus());
        data.put("settlementStatus", tx.settlementStatus());
        data.put("transferConditionsMet", tx.transferConditionsMet());
        data.put("status", tx.status());
        data.put("paymentMode", tx.paymentMode());
        data.put("providerName", tx.providerName());
        data.put("providerReference", tx.providerReference());
        data.put("createdAt", FirestoreSupport.toTimestamp(tx.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(tx.updatedAt()));
        FirestoreSupport.await(firestore.collection(SALE_TRANSACTIONS).document(tx.id().toString()).set(data));
    }

    @Override
    public Optional<SaleTransaction> findTransactionById(UUID id) {
        DocumentSnapshot snap = FirestoreSupport.await(
                firestore.collection(SALE_TRANSACTIONS).document(id.toString()).get());
        return snap.exists() ? Optional.of(toTransaction(snap)) : Optional.empty();
    }

    @Override
    public Optional<SaleTransaction> findTransactionByPurchaseRequestId(UUID purchaseRequestId) {
        return FirestoreSupport.await(
                        firestore.collection(SALE_TRANSACTIONS)
                                .whereEqualTo("purchaseRequestId", purchaseRequestId.toString())
                                .limit(1)
                                .get())
                .getDocuments().stream()
                .findFirst()
                .map(this::toTransaction);
    }

    @Override
    public List<SaleTransaction> findTransactionsByBuyer(UUID buyerId) {
        return FirestoreSupport.await(
                        firestore.collection(SALE_TRANSACTIONS).whereEqualTo("buyerId", buyerId.toString()).get())
                .getDocuments().stream()
                .map(this::toTransaction)
                .sorted(Comparator.comparing(SaleTransaction::createdAt).reversed())
                .toList();
    }

    @Override
    public List<SaleTransaction> findTransactionsBySeller(UUID sellerId) {
        return FirestoreSupport.await(
                        firestore.collection(SALE_TRANSACTIONS).whereEqualTo("sellerId", sellerId.toString()).get())
                .getDocuments().stream()
                .map(this::toTransaction)
                .sorted(Comparator.comparing(SaleTransaction::createdAt).reversed())
                .toList();
    }

    @Override
    public List<SaleTransaction> findAllTransactions() {
        return FirestoreSupport.await(firestore.collection(SALE_TRANSACTIONS).get())
                .getDocuments().stream()
                .map(this::toTransaction)
                .sorted(Comparator.comparing(SaleTransaction::createdAt).reversed())
                .toList();
    }

    @Override
    public void saveEvent(TransactionEvent event) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", event.id().toString());
        data.put("transactionId", event.transactionId().toString());
        data.put("eventType", event.eventType());
        data.put("actorUserId", event.actorUserId() != null ? event.actorUserId().toString() : null);
        data.put("actorRole", event.actorRole());
        data.put("details", event.details());
        data.put("demoMode", event.demoMode());
        data.put("createdAt", FirestoreSupport.toTimestamp(event.createdAt()));
        FirestoreSupport.await(firestore.collection(TRANSACTION_EVENTS).document(event.id().toString()).set(data));
    }

    @Override
    public List<TransactionEvent> findEventsByTransactionId(UUID transactionId) {
        return FirestoreSupport.await(
                        firestore.collection(TRANSACTION_EVENTS)
                                .whereEqualTo("transactionId", transactionId.toString())
                                .get())
                .getDocuments().stream()
                .map(this::toEvent)
                .sorted(Comparator.comparing(TransactionEvent::createdAt).reversed())
                .toList();
    }

    @Override
    public BigDecimal getCommissionRate() {
        DocumentSnapshot snap = FirestoreSupport.await(
                firestore.collection(CONFIG_COLLECTION).document(COMMISSION_DOC).get());
        if (!snap.exists()) {
            return new BigDecimal("0.02");
        }
        BigDecimal rate = FirestoreSupport.getBigDecimal(snap, "rate");
        return rate != null ? rate : new BigDecimal("0.02");
    }

    @Override
    public void setCommissionRate(BigDecimal rate) {
        Map<String, Object> data = new HashMap<>();
        data.put("rate", toDecimal(rate));
        FirestoreSupport.await(firestore.collection(CONFIG_COLLECTION).document(COMMISSION_DOC).set(data));
    }

    private static String toDecimal(BigDecimal value) {
        return value != null ? value.toPlainString() : null;
    }

    @Override
    public void saveCommissionPayment(CommissionPayment p) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", p.id().toString());
        data.put("transactionId", p.transactionId().toString());
        data.put("userId", p.userId().toString());
        data.put("partyRole", p.partyRole());
        data.put("amountDue", toDecimal(p.amountDue()));
        data.put("paymentMethod", p.paymentMethod());
        data.put("referenceNumber", p.referenceNumber());
        data.put("receiptStorageKey", p.receiptStorageKey());
        data.put("receiptFilename", p.receiptFilename());
        data.put("status", p.status());
        data.put("adminNote", p.adminNote());
        data.put("verifiedByAdminId", p.verifiedByAdminId() != null ? p.verifiedByAdminId().toString() : null);
        data.put("submittedAt", FirestoreSupport.toTimestamp(p.submittedAt()));
        data.put("reviewedAt", FirestoreSupport.toTimestamp(p.reviewedAt()));
        FirestoreSupport.await(firestore.collection("commissionPayments").document(p.id().toString()).set(data));
    }

    @Override
    public Optional<CommissionPayment> findCommissionPaymentById(UUID id) {
        DocumentSnapshot d = FirestoreSupport.await(firestore.collection("commissionPayments").document(id.toString()).get());
        return d.exists() ? Optional.of(toCommissionPayment(d)) : Optional.empty();
    }

    @Override
    public List<CommissionPayment> findCommissionPaymentsByTransaction(UUID transactionId) {
        return FirestoreSupport.await(firestore.collection("commissionPayments")
                .whereEqualTo("transactionId", transactionId.toString()).get())
                .getDocuments().stream().map(this::toCommissionPayment)
                .sorted(Comparator.comparing(CommissionPayment::submittedAt).reversed()).toList();
    }

    @Override
    public List<CommissionPayment> findAllCommissionPayments() {
        return FirestoreSupport.await(firestore.collection("commissionPayments").get())
                .getDocuments().stream().map(this::toCommissionPayment)
                .sorted(Comparator.comparing(CommissionPayment::submittedAt).reversed()).toList();
    }

    @Override
    public void saveTransactionDocument(TransactionDocument doc) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", doc.id().toString());
        data.put("transactionId", doc.transactionId().toString());
        data.put("uploadedByUserId", doc.uploadedByUserId().toString());
        data.put("documentType", doc.documentType());
        data.put("originalFilename", doc.originalFilename());
        data.put("contentType", doc.contentType());
        data.put("fileSizeBytes", doc.fileSizeBytes());
        data.put("privateFileKey", doc.privateFileKey());
        data.put("uploadedAt", FirestoreSupport.toTimestamp(doc.uploadedAt()));
        FirestoreSupport.await(firestore.collection("transactionDocuments").document(doc.id().toString()).set(data));
    }

    @Override
    public Optional<TransactionDocument> findTransactionDocumentById(UUID id) {
        DocumentSnapshot d = FirestoreSupport.await(firestore.collection("transactionDocuments").document(id.toString()).get());
        return d.exists() ? Optional.of(toDoc(d)) : Optional.empty();
    }

    @Override
    public List<TransactionDocument> findTransactionDocuments(UUID transactionId) {
        return FirestoreSupport.await(firestore.collection("transactionDocuments")
                .whereEqualTo("transactionId", transactionId.toString()).get())
                .getDocuments().stream().map(this::toDoc)
                .sorted(Comparator.comparing(TransactionDocument::uploadedAt).reversed()).toList();
    }

    @Override
    public void saveDispute(TransactionDispute disp) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", disp.id().toString());
        data.put("transactionId", disp.transactionId().toString());
        data.put("reportedByUserId", disp.reportedByUserId().toString());
        data.put("reason", disp.reason());
        data.put("description", disp.description());
        data.put("status", disp.status());
        data.put("adminResponse", disp.adminResponse());
        data.put("reviewedByAdminId", disp.reviewedByAdminId() != null ? disp.reviewedByAdminId().toString() : null);
        data.put("createdAt", FirestoreSupport.toTimestamp(disp.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(disp.updatedAt()));
        FirestoreSupport.await(firestore.collection("disputes").document(disp.id().toString()).set(data));
    }

    @Override
    public List<TransactionDispute> findDisputesByTransaction(UUID transactionId) {
        return FirestoreSupport.await(firestore.collection("disputes")
                .whereEqualTo("transactionId", transactionId.toString()).get())
                .getDocuments().stream().map(this::toDispute)
                .sorted(Comparator.comparing(TransactionDispute::createdAt).reversed()).toList();
    }

    @Override
    public List<TransactionDispute> findAllDisputes() {
        return FirestoreSupport.await(firestore.collection("disputes").get())
                .getDocuments().stream().map(this::toDispute)
                .sorted(Comparator.comparing(TransactionDispute::createdAt).reversed()).toList();
    }

    private CommissionPayment toCommissionPayment(DocumentSnapshot d) {
        return new CommissionPayment(
                FirestoreSupport.getUuid(d, "id"),
                FirestoreSupport.getUuid(d, "transactionId"),
                FirestoreSupport.getUuid(d, "userId"),
                d.getString("partyRole"),
                FirestoreSupport.getBigDecimal(d, "amountDue"),
                d.getString("paymentMethod"),
                d.getString("referenceNumber"),
                d.getString("receiptStorageKey"),
                d.getString("receiptFilename"),
                d.getString("status"),
                d.getString("adminNote"),
                FirestoreSupport.getUuid(d, "verifiedByAdminId"),
                FirestoreSupport.getInstant(d, "submittedAt"),
                FirestoreSupport.getInstant(d, "reviewedAt")
        );
    }

    private TransactionDocument toDoc(DocumentSnapshot d) {
        Long sz = d.getLong("fileSizeBytes");
        return new TransactionDocument(
                FirestoreSupport.getUuid(d, "id"),
                FirestoreSupport.getUuid(d, "transactionId"),
                FirestoreSupport.getUuid(d, "uploadedByUserId"),
                d.getString("documentType"),
                d.getString("originalFilename"),
                d.getString("contentType"),
                sz != null ? sz : 0L,
                d.getString("privateFileKey"),
                FirestoreSupport.getInstant(d, "uploadedAt")
        );
    }

    private TransactionDispute toDispute(DocumentSnapshot d) {
        return new TransactionDispute(
                FirestoreSupport.getUuid(d, "id"),
                FirestoreSupport.getUuid(d, "transactionId"),
                FirestoreSupport.getUuid(d, "reportedByUserId"),
                d.getString("reason"),
                d.getString("description"),
                d.getString("status"),
                d.getString("adminResponse"),
                FirestoreSupport.getUuid(d, "reviewedByAdminId"),
                FirestoreSupport.getInstant(d, "createdAt"),
                FirestoreSupport.getInstant(d, "updatedAt")
        );
    }

    private PurchaseRequest toPurchaseRequest(DocumentSnapshot d) {
        return new PurchaseRequest(
                FirestoreSupport.getUuid(d, "id"),
                FirestoreSupport.getUuid(d, "propertyId"),
                d.getString("propertyTitle"),
                FirestoreSupport.getUuid(d, "buyerId"),
                d.getString("buyerName"),
                FirestoreSupport.getUuid(d, "sellerId"),
                d.getString("sellerName"),
                FirestoreSupport.getBigDecimal(d, "offeredPrice"),
                d.getString("conditions"),
                d.getString("status"),
                d.getString("sellerNote"),
                FirestoreSupport.getInstant(d, "createdAt"),
                FirestoreSupport.getInstant(d, "updatedAt")
        );
    }

    private SaleTransaction toTransaction(DocumentSnapshot d) {
        return new SaleTransaction(
                FirestoreSupport.getUuid(d, "id"),
                FirestoreSupport.getUuid(d, "purchaseRequestId"),
                FirestoreSupport.getUuid(d, "propertyId"),
                d.getString("propertyTitle"),
                FirestoreSupport.getUuid(d, "buyerId"),
                d.getString("buyerName"),
                FirestoreSupport.getUuid(d, "sellerId"),
                d.getString("sellerName"),
                FirestoreSupport.getBigDecimal(d, "salePrice"),
                FirestoreSupport.getBigDecimal(d, "commissionRate"),
                FirestoreSupport.getBigDecimal(d, "commissionAmount"),
                FirestoreSupport.getBigDecimal(d, "estimatedSellerProceeds"),
                FirestoreSupport.getBigDecimal(d, "settledAmount"),
                d.getString("paymentStatus"),
                d.getString("settlementStatus"),
                Boolean.TRUE.equals(d.getBoolean("transferConditionsMet")),
                d.getString("status"),
                d.getString("paymentMode"),
                d.getString("providerName"),
                d.getString("providerReference"),
                FirestoreSupport.getInstant(d, "createdAt"),
                FirestoreSupport.getInstant(d, "updatedAt")
        );
    }

    private TransactionEvent toEvent(DocumentSnapshot d) {
        return new TransactionEvent(
                FirestoreSupport.getUuid(d, "id"),
                FirestoreSupport.getUuid(d, "transactionId"),
                d.getString("eventType"),
                FirestoreSupport.getUuid(d, "actorUserId"),
                d.getString("actorRole"),
                d.getString("details"),
                Boolean.TRUE.equals(d.getBoolean("demoMode")),
                FirestoreSupport.getInstant(d, "createdAt")
        );
    }
}
