package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.entity.BankAccountConfig;
import com.realestate.repository.payment.BankAccountConfigRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreBankAccountConfigRepository implements BankAccountConfigRepository {

    private static final String COLLECTION = "bank_account_configs";
    private final Firestore firestore;

    public FirestoreBankAccountConfigRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public Optional<BankAccountConfig> findLatest() {
        return FirestoreSupport.fetchAll(firestore.collection(COLLECTION)).stream()
                .map(this::map)
                .max(Comparator.comparing(BankAccountConfig::updatedAt, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    @Override
    public Optional<BankAccountConfig> findActive() {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("active", true))
                .stream()
                .map(this::map)
                .max(Comparator.comparing(BankAccountConfig::updatedAt, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    @Override
    public void upsert(BankAccountConfig config) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", config.id().toString());
        data.put("bankName", config.bankName());
        data.put("accountHolderName", config.accountHolderName());
        data.put("accountNumber", config.accountNumber());
        data.put("telebirrNumber", config.telebirrNumber());
        data.put("instructions", config.instructions());
        data.put("active", config.active());
        data.put("updatedBy", FirestoreSupport.uuidToString(config.updatedBy()));
        data.put("createdAt", FirestoreSupport.toTimestamp(config.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(config.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(config.id().toString()).set(data));
    }

    private BankAccountConfig map(DocumentSnapshot doc) {
        return new BankAccountConfig(
                FirestoreSupport.getUuid(doc, "id"),
                doc.getString("bankName"),
                doc.getString("accountHolderName"),
                doc.getString("accountNumber"),
                doc.getString("telebirrNumber"),
                doc.getString("instructions"),
                FirestoreSupport.getBoolean(doc, "active", true),
                FirestoreSupport.getUuid(doc, "updatedBy"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
