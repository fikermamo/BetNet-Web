package com.realestate.presentation.dto;

import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.InspectionResult;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PropertyDtos {

    private PropertyDtos() {
    }

    public record PropertyRequest(
            @NotBlank(message = "Title is required")
            @Size(min = 5, max = 200, message = "Title must be between 5 and 200 characters")
            String title,
            @NotBlank(message = "Description is required")
            @Size(min = 20, max = 5000, message = "Description must be between 20 and 5000 characters")
            String description,
            @NotNull(message = "Property type is required")
            PropertyType propertyType,
            @NotNull(message = "Listing type is required")
            ListingType listingType,
            @NotNull(message = "Price is required")
            @DecimalMin(value = "0.01", message = "Price must be greater than zero")
            BigDecimal price,
            @Size(min = 3, max = 3, message = "Currency code must be 3 characters")
            String currency,
            @Min(value = 0, message = "Bedrooms cannot be negative")
            Integer bedrooms,
            @Min(value = 0, message = "Bathrooms cannot be negative")
            Integer bathrooms,
            @NotNull(message = "Area size is required")
            @DecimalMin(value = "0.01", message = "Area size must be greater than zero")
            BigDecimal areaSize,
            @NotBlank(message = "Area unit is required")
            @Size(max = 20, message = "Area unit cannot exceed 20 characters")
            String areaUnit,
            @DecimalMin(value = "0.00", message = "Land size cannot be negative")
            BigDecimal landSize,
            @DecimalMin(value = "0.00", message = "Building size cannot be negative")
            BigDecimal buildingSize,
            @NotBlank(message = "Country is required")
            @Size(max = 100)
            String country,
            @NotBlank(message = "Region is required")
            @Size(max = 100)
            String region,
            @NotBlank(message = "City is required")
            @Size(max = 100)
            String city,
            @Size(max = 100)
            String subCity,
            @Size(max = 150)
            String neighborhood,
            @Size(max = 255)
            String addressDetails,
            BigDecimal latitude,
            BigDecimal longitude,
            @Size(max = 500)
            String videoUrl
    ) {
    }

    public record PropertyImageView(
            UUID id,
            UUID propertyId,
            String originalFilename,
            String contentType,
            long fileSizeBytes,
            int displayOrder,
            boolean primary,
            String url
    ) {
    }

    public record PropertyDocumentView(
            UUID id,
            UUID propertyId,
            DocumentType documentType,
            String originalFilename,
            String contentType,
            long fileSizeBytes,
            Instant submittedAt
    ) {
    }

    public record PropertyVerificationView(
            UUID id,
            UUID propertyId,
            VerificationStatus verificationStatus,
            UUID reviewerId,
            String reviewNotes,
            boolean inspectionRequired,
            Instant approvedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record PropertyCardView(
            UUID id,
            UUID sellerId,
            UUID ownerUserId,
            String sellerName,
            boolean sellerVerified,
            String title,
            PropertyType propertyType,
            ListingType listingType,
            BigDecimal price,
            String currency,
            Integer bedrooms,
            Integer bathrooms,
            BigDecimal areaSize,
            String areaUnit,
            String city,
            String subCity,
            String neighborhood,
            BigDecimal latitude,
            BigDecimal longitude,
            ListingStatus listingStatus,
            VerificationStatus verificationStatus,
            boolean inspectionRequired,
            UUID primaryImageId,
            String primaryImageUrl,
            boolean favorited,
            Instant createdAt,
            Instant updatedAt
    ) {
        public PropertyCardView(
                UUID id, UUID sellerId, UUID ownerUserId, String sellerName, boolean sellerVerified,
                String title, PropertyType propertyType, ListingType listingType, BigDecimal price,
                String currency, Integer bedrooms, Integer bathrooms, BigDecimal areaSize,
                String areaUnit, String city, String subCity, String neighborhood,
                ListingStatus listingStatus, VerificationStatus verificationStatus,
                boolean inspectionRequired, UUID primaryImageId, String primaryImageUrl,
                boolean favorited, Instant createdAt, Instant updatedAt) {
            this(id, sellerId, ownerUserId, sellerName, sellerVerified, title, propertyType,
                    listingType, price, currency, bedrooms, bathrooms, areaSize, areaUnit,
                    city, subCity, neighborhood, null, null, listingStatus, verificationStatus,
                    inspectionRequired, primaryImageId, primaryImageUrl, favorited,
                    createdAt, updatedAt);
        }
    }

    public record PropertyDetailView(
            PropertyCardView summary,
            String description,
            BigDecimal landSize,
            BigDecimal buildingSize,
            String country,
            String region,
            String addressDetails,
            BigDecimal latitude,
            BigDecimal longitude,
            String videoUrl,
            SellerType sellerType,
            List<PropertyImageView> images,
            List<PropertyDocumentView> documents,
            PropertyVerificationView latestVerification,
            List<PropertyVerificationView> verificationHistory
    ) {
    }

    public record ImageOrderItem(
            @NotNull UUID imageId,
            @Min(0) int displayOrder,
            boolean primary
    ) {
    }

    public record ReorderImagesRequest(
            @NotEmpty(message = "Image order list is required")
            @Valid
            List<ImageOrderItem> items
    ) {
    }

    public record UpdateListingStatusRequest(
            @NotNull(message = "Listing status is required")
            ListingStatus listingStatus,
            @Size(max = 500)
            String reason
    ) {
    }

    public record PropertyVerificationQueueView(
            UUID verificationId,
            UUID propertyId,
            String propertyTitle,
            PropertyType propertyType,
            ListingType listingType,
            BigDecimal price,
            String currency,
            String city,
            String ownerFullName,
            VerificationStatus verificationStatus,
            boolean inspectionRequired,
            String reviewNotes,
            Instant updatedAt
    ) {
    }

    public record PropertyVerificationDecisionRequest(
            @NotNull(message = "Decision is required")
            VerificationStatus decision,
            boolean inspectionRequired,
            @Size(max = 2000)
            String reviewNotes
    ) {
    }

    public record RequestInformationRequest(
            @NotBlank(message = "Information request message is required")
            @Size(max = 2000)
            String message
    ) {
    }

    public record AssignInspectionRequest(
            @NotNull(message = "Property ID is required")
            UUID propertyId,
            @NotNull(message = "Inspector user ID is required")
            UUID inspectorId,
            Instant scheduledAt
    ) {
    }

    public record ScheduleInspectionRequest(
            @NotNull(message = "Scheduled date/time is required")
            Instant scheduledAt
    ) {
    }

    public record SubmitInspectionReportRequest(
            @NotNull(message = "Inspection result is required")
            InspectionResult result,
            @NotBlank(message = "Inspection findings are required")
            @Size(max = 4000)
            String findings,
            Instant inspectionDate
    ) {
    }

    public record InspectionView(
            UUID id,
            UUID propertyId,
            String propertyTitle,
            String propertyCity,
            UUID inspectorId,
            String inspectorName,
            String inspectorEmail,
            Instant scheduledAt,
            Instant inspectionDate,
            InspectionResult inspectionResult,
            String findings,
            List<String> evidenceFileKeys,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record PublicSellerCatalogView(
            UUID userId,
            String fullName,
            boolean verifiedSeller,
            String sellerDisplayName,
            SellerType sellerType,
            String bio,
            List<PropertyCardView> activeListings
    ) {
    }

    public record FavoriteItemView(
            UUID favoriteId,
            Instant savedAt,
            PropertyCardView property
    ) {
    }

    public record SellerStatsView(
            long totalProperties,
            long publishedProperties,
            long pendingReviewProperties,
            long draftProperties,
            long attentionRequiredProperties
    ) {
    }

    public record SearchSuggestionsView(
            List<String> locations,
            List<String> titles,
            List<String> propertyTypes,
            List<String> didYouMean
    ) {
    }
}
