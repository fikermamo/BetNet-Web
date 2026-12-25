package com.realestate.service.property;

import com.realestate.domain.entity.Favorite;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.PropertyDtos.FavoriteItemView;
import com.realestate.presentation.dto.PropertyDtos.PropertyCardView;
import com.realestate.repository.property.FavoriteRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyService propertyService;

    public FavoriteService(FavoriteRepository favoriteRepository,
                           PropertyRepository propertyRepository,
                           PropertyService propertyService) {
        this.favoriteRepository = favoriteRepository;
        this.propertyRepository = propertyRepository;
        this.propertyService = propertyService;
    }

    @Transactional
    public void addFavorite(UUID buyerId, UUID propertyId) {
        propertyRepository.findPublicSummaryById(propertyId)
                .orElseThrow(() -> AppException.notFound("Published property listing not found"));
        favoriteRepository.insertIfAbsent(new Favorite(
                UUID.randomUUID(),
                buyerId,
                propertyId,
                Instant.now()
        ));
    }

    @Transactional
    public void removeFavorite(UUID buyerId, UUID propertyId) {
        favoriteRepository.delete(buyerId, propertyId);
    }

    public PagedResponse<FavoriteItemView> listFavorites(UUID buyerId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        List<Favorite> favorites = favoriteRepository.findByBuyerId(buyerId, safePage, safeSize);

        List<FavoriteItemView> items = favorites.stream()
                .map(fav -> {
                    Optional<PropertySummaryRow> row = propertyRepository.findPublicSummaryById(fav.propertyId());
                    if (row.isEmpty()) {
                        return null;
                    }
                    PropertyCardView card = propertyService.toCardView(row.get(), true);
                    return new FavoriteItemView(fav.id(), fav.createdAt(), card);
                })
                .filter(java.util.Objects::nonNull)
                .toList();

        long total = favoriteRepository.countByBuyerId(buyerId);
        return PagedResponse.of(items, safePage, safeSize, total);
    }
}
