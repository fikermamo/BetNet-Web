package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.entity.AgreementAcceptance;
import com.realestate.domain.entity.CommissionAgreement;
import com.realestate.repository.agreement.AgreementRepository;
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
public class FirestoreAgreementRepository implements AgreementRepository {

    private static final String AGREEMENTS = "agreements";
    private static final String ACCEPTANCES = "agreementAcceptances";

    private final Firestore firestore;

    public FirestoreAgreementRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void saveAgreement(CommissionAgreement a) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", a.id().toString());
        data.put("agreementType", a.agreementType());
        data.put("version", a.version());
        data.put("title", a.title());
        data.put("summary", a.summary());
        data.put("content", a.content());
        data.put("commissionRate", a.commissionRate() != null ? a.commissionRate().toPlainString() : "0.02");
        data.put("status", a.status());
        data.put("effectiveDate", FirestoreSupport.toTimestamp(a.effectiveDate()));
        data.put("createdByAdminId", a.createdByAdminId() != null ? a.createdByAdminId().toString() : null);
        data.put("createdAt", FirestoreSupport.toTimestamp(a.createdAt()));
        data.put("publishedAt", FirestoreSupport.toTimestamp(a.publishedAt()));
        FirestoreSupport.await(firestore.collection(AGREEMENTS).document(a.id().toString()).set(data));
    }

    @Override
    public Optional<CommissionAgreement> findAgreementById(UUID id) {
        DocumentSnapshot snap = FirestoreSupport.await(
                firestore.collection(AGREEMENTS).document(id.toString()).get());
        return snap.exists() ? Optional.of(toAgreement(snap)) : Optional.empty();
    }

    @Override
    public Optional<CommissionAgreement> findCurrentPublishedByType(String agreementType) {
        return findVersionsByType(agreementType).stream()
                .filter(a -> "PUBLISHED".equalsIgnoreCase(a.status()))
                .max(Comparator.comparing(a -> a.publishedAt() != null ? a.publishedAt() : a.createdAt()));
    }

    @Override
    public List<CommissionAgreement> findVersionsByType(String agreementType) {
        return FirestoreSupport.await(
                        firestore.collection(AGREEMENTS).whereEqualTo("agreementType", agreementType).get())
                .getDocuments().stream()
                .map(this::toAgreement)
                .sorted(Comparator.comparing(CommissionAgreement::createdAt).reversed())
                .toList();
    }

    @Override
    public void saveAcceptance(AgreementAcceptance acc) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", acc.id().toString());
        data.put("userId", acc.userId().toString());
        data.put("userRole", acc.userRole());
        data.put("agreementId", acc.agreementId().toString());
        data.put("agreementType", acc.agreementType());
        data.put("agreementVersion", acc.agreementVersion());
        data.put("contentSnapshot", acc.contentSnapshot());
        data.put("commissionRate", acc.commissionRate() != null ? acc.commissionRate().toPlainString() : "0.02");
        data.put("propertyId", acc.propertyId() != null ? acc.propertyId().toString() : null);
        data.put("transactionId", acc.transactionId() != null ? acc.transactionId().toString() : null);
        data.put("status", acc.status());
        data.put("acceptedAt", FirestoreSupport.toTimestamp(acc.acceptedAt()));
        FirestoreSupport.await(firestore.collection(ACCEPTANCES).document(acc.id().toString()).set(data));
    }

    @Override
    public Optional<AgreementAcceptance> findAcceptance(UUID userId, String agreementType, String agreementVersion) {
        return findAcceptancesByUser(userId).stream()
                .filter(a -> agreementType.equalsIgnoreCase(a.agreementType())
                        && agreementVersion.equals(a.agreementVersion())
                        && "ACCEPTED".equalsIgnoreCase(a.status()))
                .findFirst();
    }

    @Override
    public List<AgreementAcceptance> findAcceptancesByUser(UUID userId) {
        return FirestoreSupport.await(
                        firestore.collection(ACCEPTANCES).whereEqualTo("userId", userId.toString()).get())
                .getDocuments().stream()
                .map(this::toAcceptance)
                .sorted(Comparator.comparing(AgreementAcceptance::acceptedAt).reversed())
                .toList();
    }

    @Override
    public List<AgreementAcceptance> findAcceptancesByType(String agreementType) {
        return FirestoreSupport.await(
                        firestore.collection(ACCEPTANCES).whereEqualTo("agreementType", agreementType).get())
                .getDocuments().stream()
                .map(this::toAcceptance)
                .sorted(Comparator.comparing(AgreementAcceptance::acceptedAt).reversed())
                .toList();
    }

    private CommissionAgreement toAgreement(DocumentSnapshot d) {
        BigDecimal rate = FirestoreSupport.getBigDecimal(d, "commissionRate");
        return new CommissionAgreement(
                FirestoreSupport.getUuid(d, "id"),
                d.getString("agreementType"),
                d.getString("version"),
                d.getString("title"),
                d.getString("summary"),
                d.getString("content"),
                rate != null ? rate : new BigDecimal("0.02"),
                d.getString("status"),
                FirestoreSupport.getInstant(d, "effectiveDate"),
                FirestoreSupport.getUuid(d, "createdByAdminId"),
                FirestoreSupport.getInstant(d, "createdAt"),
                FirestoreSupport.getInstant(d, "publishedAt")
        );
    }

    private AgreementAcceptance toAcceptance(DocumentSnapshot d) {
        BigDecimal rate = FirestoreSupport.getBigDecimal(d, "commissionRate");
        return new AgreementAcceptance(
                FirestoreSupport.getUuid(d, "id"),
                FirestoreSupport.getUuid(d, "userId"),
                d.getString("userRole"),
                FirestoreSupport.getUuid(d, "agreementId"),
                d.getString("agreementType"),
                d.getString("agreementVersion"),
                d.getString("contentSnapshot"),
                rate != null ? rate : new BigDecimal("0.02"),
                FirestoreSupport.getUuid(d, "propertyId"),
                FirestoreSupport.getUuid(d, "transactionId"),
                d.getString("status"),
                FirestoreSupport.getInstant(d, "acceptedAt")
        );
    }
}
