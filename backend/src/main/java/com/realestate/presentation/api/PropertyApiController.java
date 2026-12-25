package com.realestate.presentation.api;

import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.PropertyDtos.PropertyCardView;
import com.realestate.presentation.dto.PropertyDtos.PropertyDetailView;
import com.realestate.presentation.dto.PropertyDtos.PropertyDocumentView;
import com.realestate.presentation.dto.PropertyDtos.PropertyImageView;
import com.realestate.presentation.dto.PropertyDtos.PropertyRequest;
import com.realestate.presentation.dto.PropertyDtos.PublicSellerCatalogView;
import com.realestate.presentation.dto.PropertyDtos.ReorderImagesRequest;
import com.realestate.presentation.dto.PropertyDtos.SearchSuggestionsView;
import com.realestate.presentation.dto.PropertyDtos.SellerStatsView;
import com.realestate.presentation.dto.PropertyDtos.UpdateListingStatusRequest;
import com.realestate.repository.property.PropertyRepository.SearchCriteria;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.property.PropertyService;
import com.realestate.service.property.PropertyService.AuthorizedPropertyDocument;
import com.realestate.service.property.PropertyService.AuthorizedPropertyImage;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/properties")
public class PropertyApiController {

    private final PropertyService propertyService;

    public PropertyApiController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<PropertyCardView>>> searchPublic(
            @AuthenticationPrincipal AuthenticatedUser viewer,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) PropertyType propertyType,
            @RequestParam(required = false) ListingType listingType,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer bedrooms,
            @RequestParam(required = false) Integer bathrooms,
            @RequestParam(required = false) BigDecimal minArea,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        SearchCriteria criteria = new SearchCriteria(
                query, city, propertyType, listingType, minPrice, maxPrice,
                bedrooms, bathrooms, minArea, null, sort);
        UUID viewerId = viewer == null ? null : viewer.getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Published properties retrieved",
                propertyService.searchPublicProperties(criteria, viewerId, page, size)));
    }

    @GetMapping("/suggestions")
    public ResponseEntity<ApiResponse<SearchSuggestionsView>> getSuggestions(
            @RequestParam(required = false, defaultValue = "") String q,
            @RequestParam(required = false, defaultValue = "8") int limit) {
        return ResponseEntity.ok(ApiResponse.ok("Search suggestions retrieved",
                propertyService.getPublicSearchSuggestions(q, limit)));
    }

    @GetMapping("/{propertyId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<PropertyDetailView>> getPublicDetail(
            @AuthenticationPrincipal AuthenticatedUser viewer,
            @PathVariable UUID propertyId) {
        UUID viewerId = viewer == null ? null : viewer.getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Property details retrieved",
                propertyService.getPublicPropertyDetail(propertyId, viewerId)));
    }

    @GetMapping("/{propertyId:[0-9a-fA-F\\-]{36}}/similar")
    public ResponseEntity<ApiResponse<List<PropertyCardView>>> getSimilar(
            @AuthenticationPrincipal AuthenticatedUser viewer,
            @PathVariable UUID propertyId) {
        UUID viewerId = viewer == null ? null : viewer.getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Similar properties retrieved",
                propertyService.getSimilarPublicProperties(propertyId, viewerId)));
    }

    @GetMapping("/sellers/{userId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<PublicSellerCatalogView>> getPublicSellerCatalog(
            @AuthenticationPrincipal AuthenticatedUser viewer,
            @PathVariable UUID userId) {
        UUID viewerId = viewer == null ? null : viewer.getUserId();
        return ResponseEntity.ok(ApiResponse.ok("Seller catalog retrieved",
                propertyService.getPublicSellerCatalog(userId, viewerId)));
    }

    @GetMapping("/seller-stats")
    public ResponseEntity<ApiResponse<SellerStatsView>> getSellerStats(
            @AuthenticationPrincipal AuthenticatedUser seller) {
        return ResponseEntity.ok(ApiResponse.ok("Seller portfolio statistics retrieved",
                propertyService.getSellerStats(seller.getUserId())));
    }

    @GetMapping("/images/{imageId:[0-9a-fA-F\\-]{36}}/file")
    public ResponseEntity<Resource> viewImage(
            @AuthenticationPrincipal AuthenticatedUser viewer,
            @PathVariable UUID imageId) {
        AuthorizedPropertyImage image = propertyService.loadImageForView(
                imageId,
                viewer == null ? null : viewer.getUserId(),
                viewer == null ? null : viewer.getPermissions());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.metadata().contentType()))
                .body(image.resource());
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PropertyDetailView>> createDraft(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @Valid @RequestBody PropertyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Property draft created",
                        propertyService.createDraft(seller.getUserId(), request)));
    }

    @GetMapping("/my-listings")
    public ResponseEntity<ApiResponse<PagedResponse<PropertyCardView>>> myListings(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @RequestParam(required = false) ListingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Seller properties retrieved",
                propertyService.listMyProperties(seller.getUserId(), status, page, size)));
    }

    @GetMapping("/my-listings/{propertyId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<PropertyDetailView>> myListingDetail(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID propertyId) {
        return ResponseEntity.ok(ApiResponse.ok("Property retrieved",
                propertyService.getOwnedPropertyDetail(seller.getUserId(), propertyId)));
    }

    @PutMapping("/{propertyId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<PropertyDetailView>> updateProperty(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID propertyId,
            @Valid @RequestBody PropertyRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Property updated",
                propertyService.updateProperty(seller.getUserId(), propertyId, request)));
    }

    @DeleteMapping("/{propertyId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<Void>> deleteDraft(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID propertyId) {
        propertyService.deleteDraft(seller.getUserId(), propertyId);
        return ResponseEntity.ok(ApiResponse.ok("Property draft deleted"));
    }

    @PostMapping("/{propertyId:[0-9a-fA-F\\-]{36}}/submit")
    public ResponseEntity<ApiResponse<PropertyDetailView>> submitForVerification(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID propertyId) {
        return ResponseEntity.ok(ApiResponse.ok("Property submitted for verification",
                propertyService.submitForReview(seller.getUserId(), propertyId)));
    }

    @PatchMapping("/{propertyId:[0-9a-fA-F\\-]{36}}/status")
    public ResponseEntity<ApiResponse<PropertyDetailView>> changeStatus(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID propertyId,
            @Valid @RequestBody UpdateListingStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Listing status updated",
                propertyService.changeListingStatusBySeller(seller.getUserId(), propertyId, request.listingStatus())));
    }

    @PostMapping(value = "/{propertyId:[0-9a-fA-F\\-]{36}}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PropertyImageView>> uploadImage(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID propertyId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean primary) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Property image uploaded",
                        propertyService.uploadImage(seller.getUserId(), propertyId, file, primary)));
    }

    @DeleteMapping("/images/{imageId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<Void>> deleteImage(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID imageId) {
        propertyService.deleteImage(seller.getUserId(), imageId);
        return ResponseEntity.ok(ApiResponse.ok("Property image removed"));
    }

    @PatchMapping("/images/reorder")
    public ResponseEntity<ApiResponse<List<PropertyImageView>>> reorderImages(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @Valid @RequestBody ReorderImagesRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Property images reordered",
                propertyService.reorderImages(seller.getUserId(), request)));
    }

    @PostMapping(value = "/{propertyId:[0-9a-fA-F\\-]{36}}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PropertyDocumentView>> uploadDocument(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID propertyId,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Supporting document uploaded",
                        propertyService.uploadDocument(seller.getUserId(), propertyId, documentType, file)));
    }

    @GetMapping("/documents/{documentId:[0-9a-fA-F\\-]{36}}/download")
    public ResponseEntity<Resource> downloadDocument(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID documentId) {
        AuthorizedPropertyDocument doc = propertyService.loadDocumentForDownload(
                documentId, actor.getUserId(), actor.getPermissions());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(doc.metadata().originalFilename())
                .build());
        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType(doc.metadata().contentType()))
                .body(doc.resource());
    }
}
