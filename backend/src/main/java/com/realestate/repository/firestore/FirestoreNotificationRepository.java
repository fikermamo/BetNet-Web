package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.realestate.domain.entity.Notification;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.NotificationType;
import com.realestate.repository.engagement.NotificationRepository;
import com.realestate.repository.user.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreNotificationRepository implements NotificationRepository {

    private static final String COLLECTION = "notifications";
    private final Firestore firestore;
    private final UserRepository userRepository;

    public FirestoreNotificationRepository(Firestore firestore, UserRepository userRepository) {
        this.firestore = firestore;
        this.userRepository = userRepository;
    }

    @Override
    public void insert(Notification notification) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", notification.id().toString());
        data.put("userId", notification.userId().toString());
        data.put("notificationType", notification.notificationType().name());
        data.put("title", notification.title());
        data.put("message", notification.message());
        data.put("payloadJson", notification.payloadJson());
        data.put("read", notification.read());
        data.put("createdAt", FirestoreSupport.toTimestamp(notification.createdAt()));
        data.put("readAt", FirestoreSupport.toTimestamp(notification.readAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(notification.id().toString()).set(data));
    }

    @Override
    public List<Notification> findForUser(UUID userId, boolean unreadOnly, int page, int size) {
        Query query = firestore.collection(COLLECTION).whereEqualTo("userId", userId.toString());
        if (unreadOnly) {
            query = query.whereEqualTo("read", false);
        }
        List<Notification> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(Notification::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countForUser(UUID userId, boolean unreadOnly) {
        Query query = firestore.collection(COLLECTION).whereEqualTo("userId", userId.toString());
        if (unreadOnly) {
            query = query.whereEqualTo("read", false);
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    @Override
    public int markRead(UUID notificationId, UUID userId, Instant readAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(notificationId.toString());
        return FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentSnapshot doc = FirestoreSupport.await(tx.get(ref));
            if (!doc.exists() || !userId.toString().equals(doc.getString("userId"))) {
                return 0;
            }
            if (!FirestoreSupport.getBoolean(doc, "read", false)) {
                tx.update(ref, "read", true, "readAt", FirestoreSupport.toTimestamp(readAt));
            }
            return 1;
        });
    }

    @Override
    public int markAllRead(UUID userId, Instant readAt) {
        List<QueryDocumentSnapshot> docs = FirestoreSupport.fetchAll(
                firestore.collection(COLLECTION)
                        .whereEqualTo("userId", userId.toString())
                        .whereEqualTo("read", false));
        int count = 0;
        for (QueryDocumentSnapshot d : docs) {
            FirestoreSupport.await(d.getReference().update(
                    "read", true,
                    "readAt", FirestoreSupport.toTimestamp(readAt)));
            count++;
        }
        return count;
    }

    @Override
    public List<AdminNotificationRow> findAllForAdmin(NotificationType type, int page, int size) {
        Query query = firestore.collection(COLLECTION);
        if (type != null) {
            query = query.whereEqualTo("notificationType", type.name());
        }
        List<AdminNotificationRow> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(Notification::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(n -> {
                    Optional<User> recipient = userRepository.findById(n.userId());
                    return new AdminNotificationRow(
                            n,
                            recipient.map(User::fullName).orElse("Unknown"),
                            recipient.map(User::email).orElse(null)
                    );
                })
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countAllForAdmin(NotificationType type) {
        Query query = firestore.collection(COLLECTION);
        if (type != null) {
            query = query.whereEqualTo("notificationType", type.name());
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    private Notification map(DocumentSnapshot doc) {
        return new Notification(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "userId"),
                NotificationType.valueOf(doc.getString("notificationType")),
                doc.getString("title"),
                doc.getString("message"),
                doc.getString("payloadJson"),
                FirestoreSupport.getBoolean(doc, "read", false),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "readAt")
        );
    }
}
