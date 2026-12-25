package com.realestate.service.sale;

import com.realestate.domain.entity.CommissionPayment;
import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.PurchaseRequest;
import com.realestate.domain.entity.SaleTransaction;
import com.realestate.domain.entity.TransactionDispute;
import com.realestate.domain.entity.TransactionEvent;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.sale.SaleTransactionRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BetNetFullLifecycleTest {

    @Mock private PropertyRepository propertyRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditService auditService;

    private SaleTransactionService service;
    private Map<UUID, PurchaseRequest> requests;
    private Map<UUID, SaleTransaction> transactions;
    private List<TransactionEvent> events;
    private Map<UUID, CommissionPayment> commPayments;
    private Map<UUID, TransactionDispute> disputes;

    @BeforeEach
    void setUp() {
        requests = new LinkedHashMap<>();
        transactions = new LinkedHashMap<>();
        events = new ArrayList<>();
        commPayments = new LinkedHashMap<>();
        disputes = new LinkedHashMap<>();

        SaleTransactionRepository repo = new SaleTransactionRepository() {
            public void savePurchaseRequest(PurchaseRequest r) { requests.put(r.id(), r); }
            public Optional<PurchaseRequest> findPurchaseRequestById(UUID id) { return Optional.ofNullable(requests.get(id)); }
            public List<PurchaseRequest> findPurchaseRequestsByBuyer(UUID bid) { return List.of(); }
            public List<PurchaseRequest> findPurchaseRequestsBySeller(UUID sid) { return List.of(); }
            public void saveTransaction(SaleTransaction tx) { transactions.put(tx.id(), tx); }
            public Optional<SaleTransaction> findTransactionById(UUID id) { return Optional.ofNullable(transactions.get(id)); }
            public Optional<SaleTransaction> findTransactionByPurchaseRequestId(UUID pid) {
                return transactions.values().stream().filter(t -> t.purchaseRequestId().equals(pid)).findFirst();
            }
            public List<SaleTransaction> findTransactionsByBuyer(UUID bid) { return List.of(); }
            public List<SaleTransaction> findTransactionsBySeller(UUID sid) { return List.of(); }
            public List<SaleTransaction> findAllTransactions() { return new ArrayList<>(transactions.values()); }
            public void saveEvent(TransactionEvent e) { events.add(e); }
            public List<TransactionEvent> findEventsByTransactionId(UUID tid) {
                return events.stream().filter(e -> e.transactionId().equals(tid)).toList();
            }
            public BigDecimal getCommissionRate() { return new BigDecimal("0.02"); }
            public void setCommissionRate(BigDecimal rate) {}
            public void saveCommissionPayment(CommissionPayment p) { commPayments.put(p.id(), p); }
            public Optional<CommissionPayment> findCommissionPaymentById(UUID id) { return Optional.ofNullable(commPayments.get(id)); }
            public List<CommissionPayment> findCommissionPaymentsByTransaction(UUID tid) {
                return commPayments.values().stream().filter(p -> p.transactionId().equals(tid)).toList();
            }
            public List<CommissionPayment> findAllCommissionPayments() { return new ArrayList<>(commPayments.values()); }
            public void saveTransactionDocument(com.realestate.domain.entity.TransactionDocument doc) {}
            public Optional<com.realestate.domain.entity.TransactionDocument> findTransactionDocumentById(UUID id) { return Optional.empty(); }
            public List<com.realestate.domain.entity.TransactionDocument> findTransactionDocuments(UUID tid) { return List.of(); }
            public void saveDispute(TransactionDispute d) { disputes.put(d.id(), d); }
            public List<TransactionDispute> findDisputesByTransaction(UUID tid) {
                return disputes.values().stream().filter(d -> d.transactionId().equals(tid)).toList();
            }
            public List<TransactionDispute> findAllDisputes() { return new ArrayList<>(disputes.values()); }
        };
        service = new SaleTransactionService(repo, propertyRepository, userRepository, auditService);
    }

    @Test
    void fullDualCommissionDisputeHandoverAndCompletionWorkflow() {
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID outsiderId = UUID.randomUUID();
        UUID propId = UUID.randomUUID();

        Property prop = new Property(
                propId, UUID.randomUUID(), "Bole Villa", "Verified villa.",
                PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("6000000"), "ETB",
                4, 3, new BigDecimal("350"), "sqm", null, null,
                "Ethiopia", "Addis Ababa", "Addis Ababa", "Bole", "Bole", null,
                null, null, null, ListingStatus.PUBLISHED, Instant.now(), Instant.now());
        PropertySummaryRow row = new PropertySummaryRow(
                prop, sellerId, "Seller", "Seller", SellerType.OWNER,
                VerificationStatus.APPROVED, AccountStatus.ACTIVE, null, VerificationStatus.APPROVED, false);
        User buyer = new User(buyerId, "Buyer One", "b@betnet.et", "0912345678",
                "hash", AccountStatus.ACTIVE, Instant.now(), null, Instant.now(), Instant.now());

        when(propertyRepository.findSummaryById(propId)).thenReturn(Optional.of(row));
        when(userRepository.findById(buyerId)).thenReturn(Optional.of(buyer));

        PurchaseRequest req = service.createPurchaseRequest(buyerId, propId, new BigDecimal("5200000"), "Cash");
        SaleTransaction tx = service.acceptPurchaseRequest(sellerId, req.id(), "Counter 5M");

        // Negotiate & confirm 5,000,000 ETB -> 2% buyer (100,000) + 2% seller (100,000) = 200,000 total
        tx = service.proposeOrConfirmPrice(sellerId, tx.id(), new BigDecimal("5000000"), true);
        var breakdown = service.getCommissionBreakdown(buyerId, false, tx.id());
        assertThat(breakdown.buyerCommissionAmount()).isEqualByComparingTo("100000.00");
        assertThat(breakdown.sellerCommissionAmount()).isEqualByComparingTo("100000.00");
        assertThat(breakdown.totalBetNetCommission()).isEqualByComparingTo("200000.00");

        // Unauthorized outsider cannot access
        UUID txId = tx.id();
        assertThatThrownBy(() -> service.getCommissionBreakdown(outsiderId, false, txId))
                .isInstanceOf(AppException.class);

        // Buyer & seller submit separate commission payments; rejection preserves history & allows retry
        CommissionPayment buyerPay1 = service.submitCommissionPayment(buyerId, tx.id(), "BUYER", "BANK_TRANSFER", "REF-B1", null);
        assertThat(buyerPay1.status()).isEqualTo("SUBMITTED");
        CommissionPayment rejected = service.adminVerifyCommissionPayment(adminId, buyerPay1.id(), false, "Blurry receipt");
        assertThat(rejected.status()).isEqualTo("REJECTED");

        CommissionPayment buyerPay2 = service.submitCommissionPayment(buyerId, tx.id(), "BUYER", "TELEBIRR", "REF-B2", null);
        service.adminVerifyCommissionPayment(adminId, buyerPay2.id(), true, "Verified");
        CommissionPayment sellerPay = service.submitCommissionPayment(sellerId, tx.id(), "SELLER", "BANK_TRANSFER", "REF-S1", null);
        service.adminVerifyCommissionPayment(adminId, sellerPay.id(), true, "Verified");

        // Handover confirmations
        service.confirmHandover(buyerId, tx.id());
        service.confirmHandover(sellerId, tx.id());

        // Dispute blocks completion until resolved
        TransactionDispute dispute = service.openDispute(buyerId, tx.id(), "Pending keys", "Waiting for gate keys");
        assertThatThrownBy(() -> service.adminCompleteSale(adminId, txId, "Try complete"))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("dispute");

        service.adminReviewDispute(adminId, dispute.id(), tx.id(), "RESOLVED", "Keys delivered");
        SaleTransaction completed = service.adminCompleteSale(adminId, tx.id(), "All verified");
        assertThat(completed.status()).isEqualTo("COMPLETED");
        verify(propertyRepository).updateListingStatus(org.mockito.ArgumentMatchers.eq(propId), org.mockito.ArgumentMatchers.eq(ListingStatus.SOLD), org.mockito.ArgumentMatchers.any());
    }
}
