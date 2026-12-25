package com.realestate.repository.property;

import com.realestate.domain.entity.Favorite;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface FavoriteRepository {

    void insertIfAbsent(Favorite favorite);

    int delete(UUID buyerId, UUID propertyId);

    boolean exists(UUID buyerId, UUID propertyId);

    List<Favorite> findByBuyerId(UUID buyerId, int page, int size);

    long countByBuyerId(UUID buyerId);

    Set<UUID> findFavoritePropertyIds(UUID buyerId);
}
