package com.realestate.presentation.api;

import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.PropertyDtos.FavoriteItemView;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.property.FavoriteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/favorites")
public class FavoriteApiController {

    private final FavoriteService favoriteService;

    public FavoriteApiController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<FavoriteItemView>>> listFavorites(
            @AuthenticationPrincipal AuthenticatedUser buyer,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Favorites retrieved",
                favoriteService.listFavorites(buyer.getUserId(), page, size)));
    }

    @PostMapping("/{propertyId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<Void>> addFavorite(
            @AuthenticationPrincipal AuthenticatedUser buyer,
            @PathVariable UUID propertyId) {
        favoriteService.addFavorite(buyer.getUserId(), propertyId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Property saved to favorites"));
    }

    @DeleteMapping("/{propertyId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<Void>> removeFavorite(
            @AuthenticationPrincipal AuthenticatedUser buyer,
            @PathVariable UUID propertyId) {
        favoriteService.removeFavorite(buyer.getUserId(), propertyId);
        return ResponseEntity.ok(ApiResponse.ok("Property removed from favorites"));
    }
}
