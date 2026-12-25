package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.realestate.domain.entity.PasswordResetToken;
import com.realestate.repository.user.PasswordResetTokenRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestorePasswordResetTokenRepository implements PasswordResetTokenRepository {

    private static final String COLLECTION = "password_reset_tokens";
    private final Firestore firestore;

    public FirestorePasswordResetTokenRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void insert(PasswordResetToken token) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", token.id().toString());
        data.put("userId", token.userId().toString());
        data.put("tokenHash", token.tokenHash());
        data.put("expiresAt", FirestoreSupport.toTimestamp(token.expiresAt()));
        data.put("usedAt", FirestoreSupport.toTimestamp(token.usedAt()));
        data.put("createdAt", FirestoreSupport.toTimestamp(token.createdAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(token.id().toString()).set(data));
    }

    @Override
    public Optional<PasswordResetToken> findValidByTokenHash(String tokenHash, Instant now) {
        List<QueryDocumentSnapshot> docs = FirestoreSupport.fetchAll(
                firestore.collection(COLLECTION).whereEqualTo("tokenHash", tokenHash));
        return docs.stream()
                .map(this::map)
                .filter(t -> t.usedAt() == null && t.expiresAt() != null && t.expiresAt().isAfter(now))
                .findFirst();
    }

    @Override
    public int markUsed(UUID id, Instant usedAt) {
        return FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentReference ref = firestore.collection(COLLECTION).document(id.toString());
            DocumentSnapshot doc = FirestoreSupport.await(tx.get(ref));
            if (!doc.exists() || doc.getTimestamp("usedAt") != null) {
                return 0;
            }
            tx.update(ref, "usedAt", FirestoreSupport.toTimestamp(usedAt));
            return 1;
        });
    }

    @Override
    public int invalidateUnusedForUser(UUID userId, Instant usedAt) {
        List<QueryDocumentSnapshot> docs = FirestoreSupport.fetchAll(
                firestore.collection(COLLECTION).whereEqualTo("userId", userId.toString()));
        int count = 0;
        for (QueryDocumentSnapshot d : docs) {
            if (d.getTimestamp("usedAt") == null) {
                FirestoreSupport.await(d.getReference().update("usedAt", FirestoreSupport.toTimestamp(usedAt)));
                count++;
            }
        }
        return count;
    }

    private PasswordResetToken map(DocumentSnapshot doc) {
        return new PasswordResetToken(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "userId"),
                doc.getString("tokenHash"),
                FirestoreSupport.getInstant(doc, "expiresAt"),
                FirestoreSupport.getInstant(doc, "usedAt"),
                FirestoreSupport.getInstant(doc, "createdAt")
        );
    }
}
