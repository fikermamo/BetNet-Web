package com.realestate.repository.sale;

import com.realestate.domain.entity.CommissionPayment;
import com.realestate.domain.entity.PurchaseRequest;
import com.realestate.domain.entity.SaleTransaction;
import com.realestate.domain.entity.TransactionDispute;
import com.realestate.domain.entity.TransactionDocument;
import com.realestate.domain.entity.TransactionEvent;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SaleTransactionRepository {

    void savePurchaseRequest(PurchaseRequest request);

    Optional<PurchaseRequest> findPurchaseRequestById(UUID id);

    List<PurchaseRequest> findPurchaseRequestsByBuyer(UUID buyerId);

    List<PurchaseRequest> findPurchaseRequestsBySeller(UUID sellerId);

    void saveTransaction(SaleTransaction transaction);

    Optional<SaleTransaction> findTransactionById(UUID id);

    Optional<SaleTransaction> findTransactionByPurchaseRequestId(UUID purchaseRequestId);

    List<SaleTransaction> findTransactionsByBuyer(UUID buyerId);

    List<SaleTransaction> findTransactionsBySeller(UUID sellerId);

    List<SaleTransaction> findAllTransactions();

    void saveEvent(TransactionEvent event);

    List<TransactionEvent> findEventsByTransactionId(UUID transactionId);

    BigDecimal getCommissionRate();

    void setCommissionRate(BigDecimal rate);

    void saveCommissionPayment(CommissionPayment payment);

    Optional<CommissionPayment> findCommissionPaymentById(UUID id);

    List<CommissionPayment> findCommissionPaymentsByTransaction(UUID transactionId);

    List<CommissionPayment> findAllCommissionPayments();

    void saveTransactionDocument(TransactionDocument doc);

    Optional<TransactionDocument> findTransactionDocumentById(UUID id);

    List<TransactionDocument> findTransactionDocuments(UUID transactionId);

    void saveDispute(TransactionDispute dispute);

    List<TransactionDispute> findDisputesByTransaction(UUID transactionId);

    List<TransactionDispute> findAllDisputes();
}
