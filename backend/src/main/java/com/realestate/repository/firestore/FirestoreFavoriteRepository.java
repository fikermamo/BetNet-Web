package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.entity.Favorite;
import com.realestate.repository.property.FavoriteRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreFavoriteRepository implements FavoriteRepository {

    static final String COLLECTION = "favorites";
    private final Firestore firestore;

    public FirestoreFavoriteRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    static String docId(UUID buyerId, UUID propertyId) {
        return buyerId + "_" + propertyId;
    }

    @Override
    public void insertIfAbsent(Favorite favorite) {
        String id = docId(favorite.buyerId(), favorite.propertyId());
        FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentReference ref = firestore.collection(COLLECTION).document(id);
            if (!FirestoreSupport.await(tx.get(ref)).exists()) {
                Map<String, Object> data = new HashMap<>();
                data.put("id", favorite.id().toString());
                data.put("buyerId", favorite.buyerId().toString());
                data.put("propertyId", favorite.propertyId().toString());
                data.put("createdAt", FirestoreSupport.toTimestamp(favorite.createdAt()));
                tx.set(ref, data);
            }
            return null;
        });
    }

    @Override
    public int delete(UUID buyerId, UUID propertyId) {
        DocumentReference ref = firestore.collection(COLLECTION).document(docId(buyerId, propertyId));
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        FirestoreSupport.await(ref.delete());
        return 1;
    }

    @Override
    public boolean exists(UUID buyerId, UUID propertyId) {
        return FirestoreSupport.await(
                firestore.collection(COLLECTION).document(docId(buyerId, propertyId)).get()).exists();
    }

    @Override
    public List<Favorite> findByBuyerId(UUID buyerId, int page, int size) {
        List<Favorite> all = FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("buyerId", buyerId.toString()))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(Favorite::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countByBuyerId(UUID buyerId) {
        return FirestoreSupport.await(
                firestore.collection(COLLECTION).whereEqualTo("buyerId", buyerId.toString()).count().get()).getCount();
    }

    @Override
    public Set<UUID> findFavoritePropertyIds(UUID buyerId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("buyerId", buyerId.toString()))
                .stream()
                .map(d -> FirestoreSupport.getUuid(d, "propertyId"))
                .collect(Collectors.toSet());
    }

    private Favorite map(DocumentSnapshot doc) {
        return new Favorite(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "buyerId"),
                FirestoreSupport.getUuid(doc, "propertyId"),
                FirestoreSupport.getInstant(doc, "createdAt")
        );
    }
}
