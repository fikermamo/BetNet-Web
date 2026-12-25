package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.RoleName;
import com.realestate.repository.user.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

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
public class FirestoreUserRepository implements UserRepository {

    static final String COLLECTION = "users";
    private static final String UNIQUE_EMAILS = "unique_emails";
    private static final String UNIQUE_PHONES = "unique_phones";

    private final Firestore firestore;

    public FirestoreUserRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void insert(User user) {
        String emailLower = user.email() == null ? null : user.email().trim().toLowerCase(Locale.ROOT);
        String phone = user.phone() == null || user.phone().isBlank() ? null : user.phone().trim();

        FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentReference emailGuard = emailLower == null ? null
                    : firestore.collection(UNIQUE_EMAILS).document(FirestoreSupport.sha256Hex(emailLower));
            DocumentReference phoneGuard = phone == null ? null
                    : firestore.collection(UNIQUE_PHONES).document(phone);

            if (emailGuard != null && FirestoreSupport.await(tx.get(emailGuard)).exists()) {
                throw new IllegalStateException("Duplicate email: " + emailLower);
            }
            if (phoneGuard != null && FirestoreSupport.await(tx.get(phoneGuard)).exists()) {
                throw new IllegalStateException("Duplicate phone: " + phone);
            }

            Map<String, Object> data = new HashMap<>();
            data.put("id", user.id().toString());
            data.put("fullName", user.fullName());
            data.put("email", user.email());
            data.put("emailLower", emailLower);
            data.put("phone", phone);
            data.put("passwordHash", user.passwordHash());
            data.put("accountStatus", user.accountStatus().name());
            data.put("roles", List.of());
            data.put("emailVerifiedAt", FirestoreSupport.toTimestamp(user.emailVerifiedAt()));
            data.put("phoneVerifiedAt", FirestoreSupport.toTimestamp(user.phoneVerifiedAt()));
            data.put("createdAt", FirestoreSupport.toTimestamp(user.createdAt()));
            data.put("updatedAt", FirestoreSupport.toTimestamp(user.updatedAt()));

            tx.set(firestore.collection(COLLECTION).document(user.id().toString()), data);
            if (emailGuard != null) {
                tx.set(emailGuard, Map.of("userId", user.id().toString()));
            }
            if (phoneGuard != null) {
                tx.set(phoneGuard, Map.of("userId", user.id().toString()));
            }
            return null;
        });
    }

    @Override
    public Optional<User> findById(UUID id) {
        DocumentSnapshot doc = FirestoreSupport.await(firestore.collection(COLLECTION).document(id.toString()).get());
        return doc.exists() ? Optional.of(map(doc)) : Optional.empty();
    }

    @Override
    public Optional<User> findByEmail(String normalizedEmail) {
        if (normalizedEmail == null) {
            return Optional.empty();
        }
        List<QueryDocumentSnapshot> docs = FirestoreSupport.fetchAll(
                firestore.collection(COLLECTION)
                        .whereEqualTo("emailLower", normalizedEmail.trim().toLowerCase(Locale.ROOT))
                        .limit(1));
        return docs.stream().findFirst().map(this::map);
    }

    @Override
    public Optional<User> findByPhone(String phone) {
        if (phone == null) {
            return Optional.empty();
        }
        List<QueryDocumentSnapshot> docs = FirestoreSupport.fetchAll(
                firestore.collection(COLLECTION)
                        .whereEqualTo("phone", phone.trim())
                        .limit(1));
        return docs.stream().findFirst().map(this::map);
    }

    @Override
    public Optional<User> findByLoginIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        String trimmed = identifier.trim();
        Optional<User> byEmail = findByEmail(trimmed.toLowerCase(Locale.ROOT));
        return byEmail.isPresent() ? byEmail : findByPhone(trimmed);
    }

    @Override
    public boolean existsByEmail(String normalizedEmail) {
        if (normalizedEmail == null || normalizedEmail.isBlank()) {
            return false;
        }
        return findByEmail(normalizedEmail).isPresent();
    }

    @Override
    public boolean existsByPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return false;
        }
        return findByPhone(phone).isPresent();
    }

    @Override
    public void deletePendingVerificationUser(UUID userId) {
        Optional<User> existing = findById(userId);
        if (existing.isEmpty() || existing.get().accountStatus() != AccountStatus.PENDING_VERIFICATION) {
            return;
        }
        User user = existing.get();
        for (QueryDocumentSnapshot d : FirestoreSupport.fetchAll(
                firestore.collection("email_verification_tokens").whereEqualTo("userId", userId.toString()))) {
            FirestoreSupport.await(d.getReference().delete());
        }
        for (QueryDocumentSnapshot d : FirestoreSupport.fetchAll(
                firestore.collection("password_reset_tokens").whereEqualTo("userId", userId.toString()))) {
            FirestoreSupport.await(d.getReference().delete());
        }
        if (user.email() != null) {
            FirestoreSupport.await(firestore.collection(UNIQUE_EMAILS)
                    .document(FirestoreSupport.sha256Hex(user.email().trim().toLowerCase(Locale.ROOT))).delete());
        }
        if (user.phone() != null && !user.phone().isBlank()) {
            FirestoreSupport.await(firestore.collection(UNIQUE_PHONES).document(user.phone().trim()).delete());
        }
        FirestoreSupport.await(firestore.collection(COLLECTION).document(userId.toString()).delete());
    }

    @Override
    public int updateProfile(UUID id, String fullName, String email, String phone, Instant updatedAt) {
        String newEmailLower = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        String newPhone = phone == null || phone.isBlank() ? null : phone.trim();

        return FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentReference userRef = firestore.collection(COLLECTION).document(id.toString());
            DocumentSnapshot snap = FirestoreSupport.await(tx.get(userRef));
            if (!snap.exists()) {
                return 0;
            }
            String oldEmailLower = snap.getString("emailLower");
            String oldPhone = snap.getString("phone");

            if (newEmailLower != null && !newEmailLower.equals(oldEmailLower)) {
                DocumentReference newGuard = firestore.collection(UNIQUE_EMAILS).document(FirestoreSupport.sha256Hex(newEmailLower));
                if (FirestoreSupport.await(tx.get(newGuard)).exists()) {
                    throw new IllegalStateException("Duplicate email: " + newEmailLower);
                }
                if (oldEmailLower != null) {
                    tx.delete(firestore.collection(UNIQUE_EMAILS).document(FirestoreSupport.sha256Hex(oldEmailLower)));
                }
                tx.set(newGuard, Map.of("userId", id.toString()));
            }
            if (newPhone != null && !newPhone.equals(oldPhone)) {
                DocumentReference newPhoneGuard = firestore.collection(UNIQUE_PHONES).document(newPhone);
                if (FirestoreSupport.await(tx.get(newPhoneGuard)).exists()) {
                    throw new IllegalStateException("Duplicate phone: " + newPhone);
                }
                if (oldPhone != null) {
                    tx.delete(firestore.collection(UNIQUE_PHONES).document(oldPhone));
                }
                tx.set(newPhoneGuard, Map.of("userId", id.toString()));
            }

            Map<String, Object> updates = new HashMap<>();
            updates.put("fullName", fullName);
            updates.put("email", email);
            updates.put("emailLower", newEmailLower);
            updates.put("phone", newPhone);
            updates.put("updatedAt", FirestoreSupport.toTimestamp(updatedAt));
            tx.update(userRef, updates);
            return 1;
        });
    }

    @Override
    public int updatePasswordHash(UUID id, String passwordHash, Instant updatedAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(id.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        FirestoreSupport.await(ref.update(Map.of(
                "passwordHash", passwordHash,
                "updatedAt", FirestoreSupport.toTimestamp(updatedAt))));
        return 1;
    }

    @Override
    public int markEmailVerified(UUID id, Instant verifiedAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(id.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        FirestoreSupport.await(ref.update(Map.of(
                "emailVerifiedAt", FirestoreSupport.toTimestamp(verifiedAt),
                "accountStatus", AccountStatus.ACTIVE.name(),
                "updatedAt", FirestoreSupport.toTimestamp(verifiedAt))));
        return 1;
    }

    @Override
    public int updateAccountStatus(UUID id, AccountStatus status, Instant updatedAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(id.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        FirestoreSupport.await(ref.update(Map.of(
                "accountStatus", status.name(),
                "updatedAt", FirestoreSupport.toTimestamp(updatedAt))));
        return 1;
    }

    @Override
    public List<User> findUsers(String search, RoleName role, AccountStatus status, int page, int size) {
        return FirestoreSupport.paginate(filterUsers(search, role, status), page, size);
    }

    @Override
    public long countUsers(String search, RoleName role, AccountStatus status) {
        return filterUsers(search, role, status).size();
    }

    private List<User> filterUsers(String search, RoleName role, AccountStatus status) {
        Query query = firestore.collection(COLLECTION);
        if (role != null) {
            query = query.whereArrayContains("roles", role.name());
        }
        if (status != null) {
            query = query.whereEqualTo("accountStatus", status.name());
        }
        return FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .filter(u -> search == null || search.isBlank()
                        || FirestoreSupport.containsIgnoreCase(u.fullName(), search)
                        || FirestoreSupport.containsIgnoreCase(u.email(), search)
                        || FirestoreSupport.containsIgnoreCase(u.phone(), search))
                .sorted(Comparator.comparing(User::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private User map(DocumentSnapshot doc) {
        return new User(
                FirestoreSupport.getUuid(doc, "id"),
                doc.getString("fullName"),
                doc.getString("email"),
                doc.getString("phone"),
                doc.getString("passwordHash"),
                AccountStatus.valueOf(doc.getString("accountStatus")),
                FirestoreSupport.getInstant(doc, "emailVerifiedAt"),
                FirestoreSupport.getInstant(doc, "phoneVerifiedAt"),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
