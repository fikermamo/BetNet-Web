package com.realestate.service.sale;

import com.realestate.domain.entity.CommissionPayment;
import com.realestate.domain.entity.PurchaseRequest;
import com.realestate.domain.entity.SaleTransaction;
import com.realestate.domain.entity.TransactionDispute;
import com.realestate.domain.entity.TransactionDocument;
import com.realestate.domain.entity.TransactionEvent;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.NotificationType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.sale.SaleTransactionRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.agreement.AgreementService;
import com.realestate.service.engagement.NotificationService;
import com.realestate.service.seller.FileStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SaleTransactionService {

    private static final BigDecimal MAX_COMMISSION_RATE = new BigDecimal("0.20");

    private final SaleTransactionRepository saleRepository;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private FileStorageService fileStorageService;
    private NotificationService notificationService;
    private AgreementService agreementService;

    @Autowired(required = false)
    public void setFileStorageService(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @Autowired(required = false)
    public void setNotificationService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Autowired(required = false)
    public void setAgreementService(AgreementService agreementService) {
        this.agreementService = agreementService;
    }

    public SaleTransactionService(SaleTransactionRepository saleRepository,
                                  PropertyRepository propertyRepository,
                                  UserRepository userRepository,
                                  AuditService auditService) {
        this.saleRepository = saleRepository;
        this.propertyRepository = propertyRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional
    public PurchaseRequest createPurchaseRequest(UUID buyerId, UUID propertyId, BigDecimal offeredPrice, String conditions) {
        if (offeredPrice == null || offeredPrice.compareTo(BigDecimal.ZERO) <= 0 || offeredPrice.scale() > 2) {
            throw AppException.badRequest("Offered price must be a positive amount.", "offeredPrice");
        }
        PropertySummaryRow row = propertyRepository.findSummaryById(propertyId)
                .orElseThrow(() -> AppException.notFound("Property not found"));

        if (row.ownerUserId().equals(buyerId)) {
            throw AppException.badRequest("You cannot submit a purchase request for your own property.");
        }
        if (row.property().listingStatus() != ListingStatus.PUBLISHED
                && row.property().listingStatus() != ListingStatus.APPROVED) {
            throw AppException.badRequest("Only available verified properties can receive purchase requests.");
        }
        if (row.sellerVerificationStatus() != VerificationStatus.APPROVED
                || row.latestVerificationStatus() != VerificationStatus.APPROVED) {
            throw AppException.badRequest("Both seller and property verification must be approved before purchasing.");
        }

        User buyer = userRepository.findById(buyerId)
                .orElseThrow(() -> AppException.notFound("Buyer account not found"));

        Instant now = Instant.now();
        PurchaseRequest request = new PurchaseRequest(
                UUID.randomUUID(),
                propertyId,
                row.property().title(),
                buyerId,
                buyer.fullName(),
                row.ownerUserId(),
                row.sellerDisplayName(),
                offeredPrice.setScale(2, RoundingMode.HALF_UP),
                conditions != null ? conditions.trim() : "",
                "PENDING",
                null,
                now,
                now
        );
        saleRepository.savePurchaseRequest(request);
        auditService.record(buyerId, "PURCHASE_REQUEST_CREATED", "PROPERTY", propertyId,
                Map.of("requestId", request.id().toString(), "offeredPrice", request.offeredPrice().toPlainString()));
        return request;
    }

    public List<PurchaseRequest> listMyBuyerRequests(UUID buyerId) {
        return saleRepository.findPurchaseRequestsByBuyer(buyerId);
    }

    public List<PurchaseRequest> listMySellerRequests(UUID sellerId) {
        return saleRepository.findPurchaseRequestsBySeller(sellerId);
    }

    @Transactional
    public SaleTransaction acceptPurchaseRequest(UUID sellerId, UUID requestId, String sellerNote) {
        PurchaseRequest req = saleRepository.findPurchaseRequestById(requestId)
                .orElseThrow(() -> AppException.notFound("Purchase request not found"));
        if (!req.sellerId().equals(sellerId)) {
            throw AppException.forbidden("You do not own this property purchase request");
        }
        if (!"PENDING".equals(req.status())) {
            throw AppException.badRequest("Only pending purchase requests can be accepted");
        }

        var existingTx = saleRepository.findTransactionByPurchaseRequestId(requestId);
        if (existingTx.isPresent()) {
            return existingTx.get();
        }

        PropertySummaryRow row = propertyRepository.findSummaryById(req.propertyId())
                .orElseThrow(() -> AppException.notFound("Property not found"));
        if (row.sellerVerificationStatus() != VerificationStatus.APPROVED
                || row.latestVerificationStatus() != VerificationStatus.APPROVED) {
            throw AppException.badRequest("Seller and property verification must remain approved.");
        }

        Instant now = Instant.now();
        PurchaseRequest accepted = new PurchaseRequest(
                req.id(), req.propertyId(), req.propertyTitle(), req.buyerId(), req.buyerName(),
                req.sellerId(), req.sellerName(), req.offeredPrice(), req.conditions(),
                "ACCEPTED", sellerNote != null ? sellerNote.trim() : null, req.createdAt(), now
        );
        saleRepository.savePurchaseRequest(accepted);

        BigDecimal rate = saleRepository.getCommissionRate();
        BigDecimal salePrice = req.offeredPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal commission = salePrice.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal proceeds = salePrice.subtract(commission).setScale(2, RoundingMode.HALF_UP);

        SaleTransaction tx = new SaleTransaction(
                UUID.randomUUID(),
                req.id(),
                req.propertyId(),
                req.propertyTitle(),
                req.buyerId(),
                req.buyerName(),
                req.sellerId(),
                req.sellerName(),
                salePrice,
                rate,
                commission,
                proceeds,
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                "UNPAID",
                "NOT_SETTLED",
                false,
                "INITIATED",
                "DEMO",
                "DEMO_GATEWAY",
                null,
                now,
                now
        );
        saleRepository.saveTransaction(tx);
        recordEvent(tx.id(), "TRANSACTION_INITIATED", sellerId, "SELLER",
                "Seller accepted offer for ETB " + salePrice + " (2% commission: ETB " + commission + ")", true);
        return tx;
    }

    @Transactional
    public PurchaseRequest rejectPurchaseRequest(UUID sellerId, UUID requestId, String sellerNote) {
        PurchaseRequest req = saleRepository.findPurchaseRequestById(requestId)
                .orElseThrow(() -> AppException.notFound("Purchase request not found"));
        if (!req.sellerId().equals(sellerId)) {
            throw AppException.forbidden("You do not own this property purchase request");
        }
        if (!"PENDING".equals(req.status())) {
            throw AppException.badRequest("Only pending purchase requests can be rejected");
        }
        PurchaseRequest updated = new PurchaseRequest(
                req.id(), req.propertyId(), req.propertyTitle(), req.buyerId(), req.buyerName(),
                req.sellerId(), req.sellerName(), req.offeredPrice(), req.conditions(),
                "REJECTED", sellerNote != null ? sellerNote.trim() : null, req.createdAt(), Instant.now()
        );
        saleRepository.savePurchaseRequest(updated);
        return updated;
    }

    @Transactional
    public SaleTransaction initiateBuyerPayment(UUID buyerId, UUID transactionId, String providerName, String reference) {
        SaleTransaction tx = saleRepository.findTransactionById(transactionId)
                .orElseThrow(() -> AppException.notFound("Transaction not found"));
        if (!tx.buyerId().equals(buyerId)) {
            throw AppException.forbidden("You do not have access to this transaction");
        }
        if ("CONFIRMED".equals(tx.paymentStatus())) {
            throw AppException.conflict("Payment has already been confirmed for this transaction.", "paymentStatus");
        }
        if ("PENDING".equals(tx.paymentStatus())) {
            throw AppException.conflict("A payment is already pending verification for this transaction.", "paymentStatus");
        }

        String provider = (providerName == null || providerName.isBlank()) ? "DEMO_GATEWAY" : providerName.trim().toUpperCase();
        String mode = "DEMO_GATEWAY".equals(provider) ? "DEMO" : "PROVIDER";
        String ref = (reference == null || reference.isBlank())
                ? "DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : reference.trim();

        SaleTransaction updated = new SaleTransaction(
                tx.id(), tx.purchaseRequestId(), tx.propertyId(), tx.propertyTitle(),
                tx.buyerId(), tx.buyerName(), tx.sellerId(), tx.sellerName(),
                tx.salePrice(), tx.commissionRate(), tx.commissionAmount(), tx.estimatedSellerProceeds(),
                tx.settledAmount(), "PENDING", tx.settlementStatus(), tx.transferConditionsMet(),
                "INITIATED", mode, provider, ref, tx.createdAt(), Instant.now()
        );
        saleRepository.saveTransaction(updated);
        recordEvent(tx.id(), "PAYMENT_INITIATED", buyerId, "BUYER",
                "Payment initiated via " + provider + " (Mode: " + mode + ", Ref: " + ref + ")", "DEMO".equals(mode));
        return updated;
    }

    @Transactional
    public SaleTransaction adminUpdatePaymentStatus(UUID adminId, UUID transactionId, boolean confirmed, String note) {
        SaleTransaction tx = saleRepository.findTransactionById(transactionId)
                .orElseThrow(() -> AppException.notFound("Transaction not found"));
        if ("CONFIRMED".equals(tx.paymentStatus()) && confirmed) {
            throw AppException.conflict("Duplicate payment confirmation is not allowed.", "paymentStatus");
        }

        String nextPaymentStatus = confirmed ? "CONFIRMED" : "FAILED";
        String nextStatus = confirmed ? "PAYMENT_CONFIRMED" : "FAILED";
        SaleTransaction updated = new SaleTransaction(
                tx.id(), tx.purchaseRequestId(), tx.propertyId(), tx.propertyTitle(),
                tx.buyerId(), tx.buyerName(), tx.sellerId(), tx.sellerName(),
                tx.salePrice(), tx.commissionRate(), tx.commissionAmount(), tx.estimatedSellerProceeds(),
                tx.settledAmount(), nextPaymentStatus,
                confirmed ? "PENDING_SETTLEMENT" : tx.settlementStatus(),
                tx.transferConditionsMet(), nextStatus, tx.paymentMode(), tx.providerName(), tx.providerReference(),
                tx.createdAt(), Instant.now()
        );
        saleRepository.saveTransaction(updated);
        recordEvent(tx.id(), confirmed ? "PAYMENT_CONFIRMED" : "PAYMENT_FAILED", adminId, "ADMIN",
                (note != null && !note.isBlank()) ? note.trim() : ("Payment marked " + nextPaymentStatus),
                "DEMO".equals(tx.paymentMode()));
        return updated;
    }

    @Transactional
    public SaleTransaction adminCompleteTransferAndSettle(UUID adminId, UUID transactionId, BigDecimal settledAmount, String note) {
        SaleTransaction tx = saleRepository.findTransactionById(transactionId)
                .orElseThrow(() -> AppException.notFound("Transaction not found"));
        if (!"CONFIRMED".equals(tx.paymentStatus())) {
            throw AppException.badRequest("Payment must be confirmed before completing transfer and settlement.");
        }
        if ("SETTLED".equals(tx.settlementStatus())) {
            throw AppException.conflict("Transaction is already settled.", "settlementStatus");
        }

        BigDecimal actualSettled = settledAmount != null
                ? settledAmount.setScale(2, RoundingMode.HALF_UP)
                : tx.estimatedSellerProceeds();
        if (actualSettled.compareTo(BigDecimal.ZERO) <= 0 || actualSettled.compareTo(tx.salePrice()) > 0) {
            throw AppException.badRequest("Settled amount must be positive and cannot exceed sale price.", "settledAmount");
        }

        SaleTransaction updated = new SaleTransaction(
                tx.id(), tx.purchaseRequestId(), tx.propertyId(), tx.propertyTitle(),
                tx.buyerId(), tx.buyerName(), tx.sellerId(), tx.sellerName(),
                tx.salePrice(), tx.commissionRate(), tx.commissionAmount(), tx.estimatedSellerProceeds(),
                actualSettled, tx.paymentStatus(), "SETTLED", true, "COMPLETED",
                tx.paymentMode(), tx.providerName(), tx.providerReference(),
                tx.createdAt(), Instant.now()
        );
        saleRepository.saveTransaction(updated);
        propertyRepository.updateListingStatus(tx.propertyId(), ListingStatus.SOLD, Instant.now());
        recordEvent(tx.id(), "TRANSACTION_COMPLETED_AND_SETTLED", adminId, "ADMIN",
                "Transfer conditions verified and seller proceeds settled: ETB " + actualSettled
                        + (note != null && !note.isBlank() ? " (" + note.trim() + ")" : ""),
                "DEMO".equals(tx.paymentMode()));
        return updated;
    }

    public List<SaleTransaction> listBuyerTransactions(UUID buyerId) {
        return saleRepository.findTransactionsByBuyer(buyerId);
    }

    public List<SaleTransaction> listSellerTransactions(UUID sellerId) {
        return saleRepository.findTransactionsBySeller(sellerId);
    }

    public List<SaleTransaction> listAllTransactionsForAdmin() {
        return saleRepository.findAllTransactions();
    }

    public List<TransactionEvent> listEventsForUser(UUID userId, boolean isAdmin, UUID transactionId) {
        SaleTransaction tx = saleRepository.findTransactionById(transactionId)
                .orElseThrow(() -> AppException.notFound("Transaction not found"));
        if (!isAdmin && !tx.buyerId().equals(userId) && !tx.sellerId().equals(userId)) {
            throw AppException.forbidden("You do not have access to this transaction");
        }
        return saleRepository.findEventsByTransactionId(transactionId);
    }

    public BigDecimal getCommissionRate() {
        return saleRepository.getCommissionRate();
    }

    public BigDecimal updateCommissionRate(UUID adminId, BigDecimal rate) {
        if (rate == null || rate.compareTo(BigDecimal.ZERO) < 0 || rate.compareTo(MAX_COMMISSION_RATE) > 0) {
            throw AppException.badRequest("Commission rate must be between 0.00 and 0.20 (0% to 20%).", "rate");
        }
        BigDecimal scaled = rate.setScale(4, RoundingMode.HALF_UP);
        saleRepository.setCommissionRate(scaled);
        auditService.record(adminId, "COMMISSION_RATE_UPDATED", "CONFIG", adminId,
                Map.of("rate", scaled.toPlainString()));
        return scaled;
    }

    public record CommissionBreakdown(
            UUID transactionId,
            BigDecimal finalAgreedPrice,
            BigDecimal buyerCommissionRate,
            BigDecimal sellerCommissionRate,
            BigDecimal buyerCommissionAmount,
            BigDecimal sellerCommissionAmount,
            BigDecimal totalBetNetCommission
    ) {}

    public CommissionBreakdown getCommissionBreakdown(UUID userId, boolean isAdmin, UUID transactionId) {
        SaleTransaction tx = requirePartyOrAdmin(userId, isAdmin, transactionId);
        BigDecimal buyerRate = agreementService != null
                ? agreementService.getCurrentAgreement("BUYER").commissionRate()
                : tx.commissionRate();
        BigDecimal sellerRate = tx.commissionRate();
        BigDecimal price = tx.salePrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal buyerAmt = price.multiply(buyerRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal sellerAmt = price.multiply(sellerRate).setScale(2, RoundingMode.HALF_UP);
        return new CommissionBreakdown(
                tx.id(), price, buyerRate, sellerRate, buyerAmt, sellerAmt, buyerAmt.add(sellerAmt));
    }

    @Transactional
    public SaleTransaction proposeOrConfirmPrice(UUID userId, UUID transactionId, BigDecimal proposedPrice, boolean confirm) {
        SaleTransaction tx = requirePartyOrAdmin(userId, false, transactionId);
        if ("COMPLETED".equals(tx.status()) || "CANCELLED".equals(tx.status())) {
            throw AppException.badRequest("Closed transactions cannot be modified.");
        }
        if (proposedPrice == null || proposedPrice.compareTo(BigDecimal.ZERO) <= 0 || proposedPrice.scale() > 2) {
            throw AppException.badRequest("Proposed sale price must be a positive amount.", "proposedPrice");
        }
        BigDecimal scaled = proposedPrice.setScale(2, RoundingMode.HALF_UP);
        BigDecimal commission = scaled.multiply(tx.commissionRate()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal proceeds = scaled.subtract(commission).setScale(2, RoundingMode.HALF_UP);
        String role = tx.buyerId().equals(userId) ? "BUYER" : "SELLER";
        String nextStatus = confirm ? "PRICE_AGREED" : "NEGOTIATING";
        SaleTransaction updated = new SaleTransaction(
                tx.id(), tx.purchaseRequestId(), tx.propertyId(), tx.propertyTitle(),
                tx.buyerId(), tx.buyerName(), tx.sellerId(), tx.sellerName(),
                scaled, tx.commissionRate(), commission, proceeds, tx.settledAmount(),
                tx.paymentStatus(), tx.settlementStatus(), tx.transferConditionsMet(),
                nextStatus, tx.paymentMode(), tx.providerName(), tx.providerReference(),
                tx.createdAt(), Instant.now()
        );
        saleRepository.saveTransaction(updated);
        recordEvent(tx.id(), confirm ? "PRICE_CONFIRMED" : "PRICE_PROPOSED", userId, role,
                role + (confirm ? " confirmed final agreed price ETB " : " proposed sale price ETB ") + scaled, false);
        notifySafely(tx.buyerId().equals(userId) ? tx.sellerId() : tx.buyerId(),
                confirm ? "Sale Price Confirmed" : "New Price Proposal",
                "Price update on " + tx.propertyTitle() + ": ETB " + scaled);
        return updated;
    }

    @Transactional
    public TransactionDocument uploadTransactionDocument(UUID userId, UUID transactionId, String documentType, MultipartFile file) {
        SaleTransaction tx = requirePartyOrAdmin(userId, false, transactionId);
        if (fileStorageService == null) {
            throw AppException.badRequest("File storage is not configured.");
        }
        var stored = fileStorageService.storePropertyDocument(tx.propertyId(), file);
        TransactionDocument doc = new TransactionDocument(
                UUID.randomUUID(),
                tx.id(),
                userId,
                (documentType == null || documentType.isBlank()) ? "SALE_AGREEMENT" : documentType.trim().toUpperCase(),
                stored.sanitizedFilename(),
                stored.detectedContentType(),
                stored.fileSizeBytes(),
                stored.privateFileKey(),
                Instant.now()
        );
        saleRepository.saveTransactionDocument(doc);
        recordEvent(tx.id(), "SALE_AGREEMENT_SUBMITTED", userId,
                tx.buyerId().equals(userId) ? "BUYER" : "SELLER",
                "Uploaded transaction document: " + doc.originalFilename(), false);
        return doc;
    }

    public List<TransactionDocument> listTransactionDocuments(UUID userId, boolean isAdmin, UUID transactionId) {
        requirePartyOrAdmin(userId, isAdmin, transactionId);
        return saleRepository.findTransactionDocuments(transactionId);
    }

    public record AuthorizedTransactionDoc(TransactionDocument metadata, Resource resource) {}

    public AuthorizedTransactionDoc downloadTransactionDocument(UUID userId, boolean isAdmin, UUID docId) {
        TransactionDocument doc = saleRepository.findTransactionDocumentById(docId)
                .orElseThrow(() -> AppException.notFound("Transaction document not found"));
        requirePartyOrAdmin(userId, isAdmin, doc.transactionId());
        return new AuthorizedTransactionDoc(doc, fileStorageService.loadAsResource(doc.privateFileKey()));
    }

    @Transactional
    public CommissionPayment submitCommissionPayment(UUID userId,
                                                   UUID transactionId,
                                                   String partyRole,
                                                   String paymentMethod,
                                                   String referenceNumber,
                                                   MultipartFile receiptFile) {
        SaleTransaction tx = requirePartyOrAdmin(userId, false, transactionId);
        String role = tx.buyerId().equals(userId) ? "BUYER" : "SELLER";
        if (partyRole != null && !partyRole.equalsIgnoreCase(role)) {
            throw AppException.forbidden("You can only submit commission payments for your own party role.");
        }
        boolean alreadyVerified = saleRepository.findCommissionPaymentsByTransaction(tx.id()).stream()
                .anyMatch(p -> role.equalsIgnoreCase(p.partyRole()) && "VERIFIED".equalsIgnoreCase(p.status()));
        if (alreadyVerified) {
            throw AppException.conflict("Commission payment for " + role + " is already verified.", "status");
        }
        if (referenceNumber == null || referenceNumber.isBlank()) {
            throw AppException.badRequest("Payment reference number is required.", "referenceNumber");
        }
        BigDecimal rate = "BUYER".equals(role) && agreementService != null
                ? agreementService.getCurrentAgreement("BUYER").commissionRate()
                : tx.commissionRate();
        BigDecimal amountDue = tx.salePrice().multiply(rate).setScale(2, RoundingMode.HALF_UP);

        String key = null;
        String filename = null;
        if (receiptFile != null && !receiptFile.isEmpty() && fileStorageService != null) {
            var stored = fileStorageService.storePaymentReceipt(tx.id(), receiptFile);
            key = stored.privateFileKey();
            filename = stored.sanitizedFilename();
        }
        CommissionPayment payment = new CommissionPayment(
                UUID.randomUUID(),
                tx.id(),
                userId,
                role,
                amountDue,
                (paymentMethod == null || paymentMethod.isBlank()) ? "BANK_TRANSFER" : paymentMethod.trim().toUpperCase(),
                referenceNumber.trim(),
                key,
                filename,
                "SUBMITTED",
                null,
                null,
                Instant.now(),
                null
        );
        saleRepository.saveCommissionPayment(payment);
        recordEvent(tx.id(), "COMMISSION_PAYMENT_SUBMITTED", userId, role,
                role + " submitted commission payment receipt (" + payment.paymentMethod() + ", Ref: " + payment.referenceNumber() + ")", false);
        return payment;
    }

    public List<CommissionPayment> listCommissionPayments(UUID userId, boolean isAdmin, UUID transactionId) {
        requirePartyOrAdmin(userId, isAdmin, transactionId);
        return saleRepository.findCommissionPaymentsByTransaction(transactionId);
    }

    public List<CommissionPayment> listAllCommissionPaymentsForAdmin() {
        return saleRepository.findAllCommissionPayments();
    }

    @Transactional
    public CommissionPayment adminVerifyCommissionPayment(UUID adminId, UUID paymentId, boolean approved, String note) {
        CommissionPayment p = saleRepository.findCommissionPaymentById(paymentId)
                .orElseThrow(() -> AppException.notFound("Commission payment not found"));
        if ("VERIFIED".equalsIgnoreCase(p.status()) && approved) {
            throw AppException.conflict("Commission payment is already verified.", "status");
        }
        if (!approved && (note == null || note.isBlank())) {
            throw AppException.badRequest("Rejection reason is required.", "note");
        }
        String nextStatus = approved ? "VERIFIED" : "REJECTED";
        CommissionPayment updated = new CommissionPayment(
                p.id(), p.transactionId(), p.userId(), p.partyRole(), p.amountDue(),
                p.paymentMethod(), p.referenceNumber(), p.receiptStorageKey(), p.receiptFilename(),
                nextStatus, note != null ? note.trim() : null, adminId, p.submittedAt(), Instant.now()
        );
        saleRepository.saveCommissionPayment(updated);
        recordEvent(p.transactionId(), approved ? "COMMISSION_PAYMENT_VERIFIED" : "COMMISSION_PAYMENT_REJECTED",
                adminId, "ADMIN", p.partyRole() + " commission payment " + nextStatus + (note != null ? ": " + note.trim() : ""), false);
        notifySafely(p.userId(),
                approved ? "Commission Payment Verified" : "Commission Payment Rejected",
                "Your commission payment (" + p.referenceNumber() + ") was " + nextStatus + ".");
        return updated;
    }

    @Transactional
    public SaleTransaction confirmHandover(UUID userId, UUID transactionId) {
        SaleTransaction tx = requirePartyOrAdmin(userId, false, transactionId);
        if ("COMPLETED".equals(tx.status()) || "DISPUTED".equals(tx.status())) {
            throw AppException.badRequest("Handover cannot be confirmed in status " + tx.status());
        }
        String role = tx.buyerId().equals(userId) ? "BUYER" : "SELLER";
        recordEvent(tx.id(), role + "_HANDOVER_CONFIRMED", userId, role,
                role + " confirmed property handover occurred.", false);
        SaleTransaction updated = new SaleTransaction(
                tx.id(), tx.purchaseRequestId(), tx.propertyId(), tx.propertyTitle(),
                tx.buyerId(), tx.buyerName(), tx.sellerId(), tx.sellerName(),
                tx.salePrice(), tx.commissionRate(), tx.commissionAmount(), tx.estimatedSellerProceeds(),
                tx.settledAmount(), tx.paymentStatus(), tx.settlementStatus(), true,
                "UNDER_ADMIN_REVIEW", tx.paymentMode(), tx.providerName(), tx.providerReference(),
                tx.createdAt(), Instant.now()
        );
        saleRepository.saveTransaction(updated);
        return updated;
    }

    @Transactional
    public TransactionDispute openDispute(UUID userId, UUID transactionId, String reason, String description) {
        SaleTransaction tx = requirePartyOrAdmin(userId, false, transactionId);
        if (reason == null || reason.isBlank() || description == null || description.isBlank()) {
            throw AppException.badRequest("Dispute reason and description are required.", "reason");
        }
        Instant now = Instant.now();
        TransactionDispute dispute = new TransactionDispute(
                UUID.randomUUID(), tx.id(), userId, reason.trim(), description.trim(),
                "OPEN", null, null, now, now
        );
        saleRepository.saveDispute(dispute);
        saleRepository.saveTransaction(new SaleTransaction(
                tx.id(), tx.purchaseRequestId(), tx.propertyId(), tx.propertyTitle(),
                tx.buyerId(), tx.buyerName(), tx.sellerId(), tx.sellerName(),
                tx.salePrice(), tx.commissionRate(), tx.commissionAmount(), tx.estimatedSellerProceeds(),
                tx.settledAmount(), tx.paymentStatus(), tx.settlementStatus(), tx.transferConditionsMet(),
                "DISPUTED", tx.paymentMode(), tx.providerName(), tx.providerReference(),
                tx.createdAt(), now
        ));
        recordEvent(tx.id(), "DISPUTE_OPENED", userId,
                tx.buyerId().equals(userId) ? "BUYER" : "SELLER",
                "Dispute opened: " + dispute.reason(), false);
        return dispute;
    }

    @Transactional
    public TransactionDispute adminReviewDispute(UUID adminId, UUID disputeId, UUID transactionId, String status, String response) {
        List<TransactionDispute> list = saleRepository.findDisputesByTransaction(transactionId);
        TransactionDispute target = list.stream().filter(d -> d.id().equals(disputeId)).findFirst()
                .orElseThrow(() -> AppException.notFound("Dispute not found"));
        String nextStatus = (status == null || status.isBlank()) ? "RESOLVED" : status.trim().toUpperCase();
        TransactionDispute updated = new TransactionDispute(
                target.id(), target.transactionId(), target.reportedByUserId(), target.reason(),
                target.description(), nextStatus, response != null ? response.trim() : null,
                adminId, target.createdAt(), Instant.now()
        );
        saleRepository.saveDispute(updated);
        boolean stillOpen = saleRepository.findDisputesByTransaction(transactionId).stream()
                .anyMatch(d -> "OPEN".equalsIgnoreCase(d.status()) || "UNDER_REVIEW".equalsIgnoreCase(d.status()));
        if (!stillOpen && ("RESOLVED".equals(nextStatus) || "CLOSED".equals(nextStatus))) {
            saleRepository.findTransactionById(transactionId).ifPresent(tx -> {
                if ("DISPUTED".equalsIgnoreCase(tx.status())) {
                    saleRepository.saveTransaction(new SaleTransaction(
                            tx.id(), tx.purchaseRequestId(), tx.propertyId(), tx.propertyTitle(),
                            tx.buyerId(), tx.buyerName(), tx.sellerId(), tx.sellerName(),
                            tx.salePrice(), tx.commissionRate(), tx.commissionAmount(), tx.estimatedSellerProceeds(),
                            tx.settledAmount(), tx.paymentStatus(), tx.settlementStatus(), tx.transferConditionsMet(),
                            "UNDER_ADMIN_REVIEW", tx.paymentMode(), tx.providerName(), tx.providerReference(),
                            tx.createdAt(), Instant.now()
                    ));
                }
            });
        }
        recordEvent(transactionId, "DISPUTE_REVIEWED", adminId, "ADMIN",
                "Dispute marked " + nextStatus, false);
        return updated;
    }

    @Transactional
    public SaleTransaction adminCompleteSale(UUID adminId, UUID transactionId, String note) {
        SaleTransaction tx = saleRepository.findTransactionById(transactionId)
                .orElseThrow(() -> AppException.notFound("Transaction not found"));
        boolean hasOpenDispute = saleRepository.findDisputesByTransaction(transactionId).stream()
                .anyMatch(d -> "OPEN".equalsIgnoreCase(d.status()) || "UNDER_REVIEW".equalsIgnoreCase(d.status()));
        if (hasOpenDispute || "DISPUTED".equalsIgnoreCase(tx.status())) {
            throw AppException.badRequest("Cannot complete transaction while a dispute is unresolved.");
        }
        List<TransactionEvent> events = saleRepository.findEventsByTransactionId(transactionId);
        boolean buyerHandover = events.stream().anyMatch(e -> "BUYER_HANDOVER_CONFIRMED".equals(e.eventType()));
        boolean sellerHandover = events.stream().anyMatch(e -> "SELLER_HANDOVER_CONFIRMED".equals(e.eventType()));
        if (!buyerHandover || !sellerHandover) {
            throw AppException.badRequest("Both buyer and seller handover confirmations are required before completion.");
        }
        List<CommissionPayment> payments = saleRepository.findCommissionPaymentsByTransaction(transactionId);
        boolean buyerCommPaid = payments.stream().anyMatch(p -> "BUYER".equals(p.partyRole()) && "VERIFIED".equals(p.status()));
        boolean sellerCommPaid = payments.stream().anyMatch(p -> "SELLER".equals(p.partyRole()) && "VERIFIED".equals(p.status()));
        if (!buyerCommPaid || !sellerCommPaid) {
            throw AppException.badRequest("Both buyer and seller commission payments must be verified by an administrator.");
        }

        Instant now = Instant.now();
        SaleTransaction completed = new SaleTransaction(
                tx.id(), tx.purchaseRequestId(), tx.propertyId(), tx.propertyTitle(),
                tx.buyerId(), tx.buyerName(), tx.sellerId(), tx.sellerName(),
                tx.salePrice(), tx.commissionRate(), tx.commissionAmount(), tx.estimatedSellerProceeds(),
                tx.estimatedSellerProceeds(), "CONFIRMED", "SETTLED", true, "COMPLETED",
                tx.paymentMode(), tx.providerName(), tx.providerReference(),
                tx.createdAt(), now
        );
        saleRepository.saveTransaction(completed);
        propertyRepository.updateListingStatus(tx.propertyId(), ListingStatus.SOLD, now);
        recordEvent(tx.id(), "TRANSACTION_COMPLETED", adminId, "ADMIN",
                "Sale completed and property marked SOLD" + (note != null && !note.isBlank() ? ": " + note.trim() : ""), false);
        notifySafely(tx.buyerId(), "Transaction Completed", tx.propertyTitle() + " purchase is completed.");
        notifySafely(tx.sellerId(), "Sale Completed", tx.propertyTitle() + " sale is completed and marked SOLD.");
        return completed;
    }

    public List<TransactionDispute> listDisputes(UUID userId, boolean isAdmin, UUID transactionId) {
        requirePartyOrAdmin(userId, isAdmin, transactionId);
        return saleRepository.findDisputesByTransaction(transactionId);
    }

    private SaleTransaction requirePartyOrAdmin(UUID userId, boolean isAdmin, UUID transactionId) {
        SaleTransaction tx = saleRepository.findTransactionById(transactionId)
                .orElseThrow(() -> AppException.notFound("Transaction not found"));
        if (!isAdmin && !tx.buyerId().equals(userId) && !tx.sellerId().equals(userId)) {
            throw AppException.forbidden("You do not have access to this transaction");
        }
        return tx;
    }

    private void notifySafely(UUID userId, String title, String msg) {
        if (notificationService != null && userId != null) {
            notificationService.notifySafely(userId, NotificationType.PAYMENT_UPDATE, title, msg, Map.of());
        }
    }

    private void recordEvent(UUID txId, String type, UUID actorId, String role, String details, boolean demoMode) {
        saleRepository.saveEvent(new TransactionEvent(
                UUID.randomUUID(), txId, type, actorId, role, details, demoMode, Instant.now()));
    }
}
