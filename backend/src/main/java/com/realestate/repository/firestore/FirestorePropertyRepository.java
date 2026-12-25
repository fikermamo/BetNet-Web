package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.PropertyImage;
import com.realestate.domain.entity.PropertyInspection;
import com.realestate.domain.entity.PropertyVerification;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.InspectionResult;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.repository.property.PropertyMediaRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.seller.SellerProfileRepository;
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
public class FirestorePropertyRepository implements PropertyRepository {

    static final String COLLECTION = "properties";

    private final Firestore firestore;
    private final SellerProfileRepository sellerProfileRepository;
    private final UserRepository userRepository;
    private final PropertyMediaRepository mediaRepository;

    public FirestorePropertyRepository(Firestore firestore,
                                       SellerProfileRepository sellerProfileRepository,
                                       UserRepository userRepository,
                                       PropertyMediaRepository mediaRepository) {
        this.firestore = firestore;
        this.sellerProfileRepository = sellerProfileRepository;
        this.userRepository = userRepository;
        this.mediaRepository = mediaRepository;
    }

    @Override
    public void insert(Property property) {
        save(property);
    }

    @Override
    public int update(Property property) {
        DocumentReference ref = firestore.collection(COLLECTION).document(property.id().toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        save(property);
        return 1;
    }

    @Override
    public int updateListingStatus(UUID propertyId, ListingStatus status, Instant updatedAt) {
        DocumentReference ref = firestore.collection(COLLECTION).document(propertyId.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        FirestoreSupport.await(ref.update(
                "listingStatus", status.name(),
                "updatedAt", FirestoreSupport.toTimestamp(updatedAt)));
        return 1;
    }

    @Override
    public int deleteById(UUID propertyId) {
        DocumentReference ref = firestore.collection(COLLECTION).document(propertyId.toString());
        if (!FirestoreSupport.await(ref.get()).exists()) {
            return 0;
        }
        String pid = propertyId.toString();
        deleteWhere(FirestorePropertyMediaRepository.IMAGES, "propertyId", pid);
        deleteWhere(FirestorePropertyMediaRepository.DOCUMENTS, "propertyId", pid);
        deleteWhere(FirestorePropertyVerificationRepository.COLLECTION, "propertyId", pid);
        deleteWhere(FirestorePropertyInspectionRepository.COLLECTION, "propertyId", pid);
        deleteWhere(FirestoreFavoriteRepository.COLLECTION, "propertyId", pid);
        FirestoreSupport.await(ref.delete());
        return 1;
    }

    @Override
    public Optional<Property> findById(UUID propertyId) {
        DocumentSnapshot doc = FirestoreSupport.await(
                firestore.collection(COLLECTION).document(propertyId.toString()).get());
        return doc.exists() ? Optional.of(map(doc)) : Optional.empty();
    }

    @Override
    public Optional<PropertySummaryRow> findSummaryById(UUID propertyId) {
        return findById(propertyId).map(this::toSummary);
    }

    @Override
    public Optional<PropertySummaryRow> findPublicSummaryById(UUID propertyId) {
        return findSummaryById(propertyId).filter(this::isPubliclyEligible);
    }

    @Override
    public List<PropertySummaryRow> findPublicListings(SearchCriteria criteria, int page, int size) {
        List<PropertySummaryRow> matched = filterPublic(criteria, true).stream()
                .sorted(comparatorFor(criteria.sort()))
                .toList();
        return FirestoreSupport.paginate(matched, page, size);
    }

    @Override
    public List<PropertySummaryRow> findPublicStructuredMatches(SearchCriteria criteria) {
        return filterPublic(criteria, false).stream()
                .sorted(comparatorFor("newest"))
                .limit(500)
                .toList();
    }

    @Override
    public long countPublicListings(SearchCriteria criteria) {
        return filterPublic(criteria, true).size();
    }

    @Override
    public List<PropertySummaryRow> findSellerListings(UUID sellerId, ListingStatus status, int page, int size) {
        Query query = firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString());
        if (status != null) {
            query = query.whereEqualTo("listingStatus", status.name());
        }
        List<PropertySummaryRow> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(Property::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countSellerListings(UUID sellerId, ListingStatus status) {
        Query query = firestore.collection(COLLECTION).whereEqualTo("sellerId", sellerId.toString());
        if (status != null) {
            query = query.whereEqualTo("listingStatus", status.name());
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    @Override
    public List<PropertySummaryRow> findAdminListings(String search,
                                                      PropertyType propertyType,
                                                      ListingStatus listingStatus,
                                                      int page,
                                                      int size) {
        return FirestoreSupport.paginate(filterAdmin(search, propertyType, listingStatus), page, size);
    }

    @Override
    public long countAdminListings(String search, PropertyType propertyType, ListingStatus listingStatus) {
        return filterAdmin(search, propertyType, listingStatus).size();
    }

    @Override
    public List<PropertySummaryRow> findSimilarPublicProperties(UUID excludePropertyId,
                                                                PropertyType propertyType,
                                                                String city,
                                                                int limit) {
        String cityLower = city == null ? "" : city.toLowerCase(Locale.ROOT);
        return FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION).whereEqualTo("listingStatus", ListingStatus.PUBLISHED.name()))
                .stream()
                .map(this::map)
                .filter(p -> !p.id().equals(excludePropertyId))
                .filter(p -> p.propertyType() == propertyType
                        || (p.city() != null && p.city().toLowerCase(Locale.ROOT).equals(cityLower)))
                .map(this::toSummary)
                .filter(this::isPubliclyEligible)
                .sorted(comparatorFor("newest"))
                .limit(limit)
                .toList();
    }

    @Override
    public int countPublishedBySeller(UUID sellerId) {
        return (int) FirestoreSupport.await(
                firestore.collection(COLLECTION)
                        .whereEqualTo("sellerId", sellerId.toString())
                        .whereEqualTo("listingStatus", ListingStatus.PUBLISHED.name())
                        .count()
                        .get()).getCount();
    }

    @Override
    public int hideExcessPublishedListings(UUID sellerId, int keepCount, Instant now) {
        List<Property> published = FirestoreSupport.fetchAll(
                        firestore.collection(COLLECTION)
                                .whereEqualTo("sellerId", sellerId.toString())
                                .whereEqualTo("listingStatus", ListingStatus.PUBLISHED.name()))
                .stream()
                .map(this::map)
                .sorted(Comparator.comparing(Property::updatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Property::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        int safeKeep = Math.max(0, keepCount);
        if (published.size() <= safeKeep) {
            return 0;
        }
        int hidden = 0;
        for (int i = safeKeep; i < published.size(); i++) {
            hidden += updateListingStatus(published.get(i).id(), ListingStatus.HIDDEN, now);
        }
        return hidden;
    }

    private List<PropertySummaryRow> filterPublic(SearchCriteria c, boolean applyTextFilters) {
        Query query = firestore.collection(COLLECTION)
                .whereEqualTo("listingStatus", ListingStatus.PUBLISHED.name());
        if (c.sellerId() != null) {
            query = query.whereEqualTo("sellerId", c.sellerId().toString());
        }
        if (c.propertyType() != null) {
            query = query.whereEqualTo("propertyType", c.propertyType().name());
        }
        if (c.listingType() != null) {
            query = query.whereEqualTo("listingType", c.listingType().name());
        }
        return FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .filter(p -> matchesStructuredCriteria(p, c))
                .filter(p -> !applyTextFilters || matchesTextCriteria(p, c))
                .map(this::toSummary)
                .filter(this::isPubliclyEligible)
                .toList();
    }

    private List<PropertySummaryRow> filterAdmin(String search, PropertyType propertyType, ListingStatus listingStatus) {
        Query query = firestore.collection(COLLECTION);
        if (propertyType != null) {
            query = query.whereEqualTo("propertyType", propertyType.name());
        }
        if (listingStatus != null) {
            query = query.whereEqualTo("listingStatus", listingStatus.name());
        }
        return FirestoreSupport.fetchAll(query).stream()
                .map(this::map)
                .sorted(Comparator.comparing(Property::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .filter(row -> search == null || search.isBlank()
                        || FirestoreSupport.containsIgnoreCase(row.property().title(), search)
                        || FirestoreSupport.containsIgnoreCase(row.property().city(), search)
                        || FirestoreSupport.containsIgnoreCase(row.ownerFullName(), search))
                .toList();
    }

    private boolean matchesStructuredCriteria(Property p, SearchCriteria c) {
        if (c.minPrice() != null && (p.price() == null || p.price().compareTo(c.minPrice()) < 0)) {
            return false;
        }
        if (c.maxPrice() != null && (p.price() == null || p.price().compareTo(c.maxPrice()) > 0)) {
            return false;
        }
        if (c.minBedrooms() != null && (p.bedrooms() == null ? 0 : p.bedrooms()) < c.minBedrooms()) {
            return false;
        }
        if (c.minBathrooms() != null && (p.bathrooms() == null ? 0 : p.bathrooms()) < c.minBathrooms()) {
            return false;
        }
        if (c.minArea() != null && (p.areaSize() == null || p.areaSize().compareTo(c.minArea()) < 0)) {
            return false;
        }
        return true;
    }

    private boolean matchesTextCriteria(Property p, SearchCriteria c) {
        if (c.city() != null && !c.city().isBlank()) {
            boolean cityMatch = FirestoreSupport.containsIgnoreCase(p.city(), c.city())
                    || FirestoreSupport.containsIgnoreCase(p.subCity(), c.city())
                    || FirestoreSupport.containsIgnoreCase(p.neighborhood(), c.city());
            if (!cityMatch) {
                return false;
            }
        }
        if (c.query() != null && !c.query().isBlank()) {
            return FirestoreSupport.containsIgnoreCase(p.title(), c.query())
                    || FirestoreSupport.containsIgnoreCase(p.description(), c.query())
                    || FirestoreSupport.containsIgnoreCase(p.city(), c.query())
                    || FirestoreSupport.containsIgnoreCase(p.neighborhood(), c.query());
        }
        return true;
    }

    private boolean isPubliclyEligible(PropertySummaryRow row) {
        if (row.property().listingStatus() != ListingStatus.PUBLISHED
                || row.ownerAccountStatus() != AccountStatus.ACTIVE
                || row.sellerVerificationStatus() != VerificationStatus.APPROVED
                || row.latestVerificationStatus() != VerificationStatus.APPROVED) {
            return false;
        }
        if (!row.inspectionRequired()) {
            return true;
        }
        return hasPassedInspection(row.property().id());
    }

    private boolean hasPassedInspection(UUID propertyId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(FirestorePropertyInspectionRepository.COLLECTION)
                                .whereEqualTo("propertyId", propertyId.toString()))
                .stream()
                .map(d -> InspectionResult.valueOf(d.getString("inspectionResult")))
                .anyMatch(r -> r == InspectionResult.PASSED || r == InspectionResult.COMPLETED);
    }

    private Comparator<PropertySummaryRow> comparatorFor(String sort) {
        String key = sort == null ? "newest" : sort;
        return switch (key) {
            case "price_asc" -> Comparator.comparing((PropertySummaryRow r) -> r.property().price(),
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(r -> r.property().createdAt(), Comparator.nullsLast(Comparator.reverseOrder()));
            case "price_desc" -> Comparator.comparing((PropertySummaryRow r) -> r.property().price(),
                            Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(r -> r.property().createdAt(), Comparator.nullsLast(Comparator.reverseOrder()));
            case "area_desc" -> Comparator.comparing((PropertySummaryRow r) -> r.property().areaSize(),
                            Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(r -> r.property().createdAt(), Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparing((PropertySummaryRow r) -> r.property().createdAt(),
                    Comparator.nullsLast(Comparator.reverseOrder()));
        };
    }

    private PropertySummaryRow toSummary(Property property) {
        Optional<SellerProfile> seller = sellerProfileRepository.findById(property.sellerId());
        UUID ownerUserId = seller.map(SellerProfile::userId).orElse(null);
        Optional<User> owner = ownerUserId == null ? Optional.empty() : userRepository.findById(ownerUserId);
        UUID primaryImageId = mediaRepository.findImagesByPropertyId(property.id()).stream()
                .findFirst().map(PropertyImage::id).orElse(null);
        Optional<PropertyVerification> latestVerif = FirestoreSupport.fetchAll(
                        firestore.collection(FirestorePropertyVerificationRepository.COLLECTION)
                                .whereEqualTo("propertyId", property.id().toString()))
                .stream()
                .map(d -> new PropertyVerification(
                        FirestoreSupport.getUuid(d, "id"),
                        FirestoreSupport.getUuid(d, "propertyId"),
                        VerificationStatus.valueOf(d.getString("verificationStatus")),
                        FirestoreSupport.getUuid(d, "reviewerId"),
                        d.getString("reviewNotes"),
                        FirestoreSupport.getBoolean(d, "inspectionRequired", false),
                        FirestoreSupport.getInstant(d, "approvedAt"),
                        FirestoreSupport.getInstant(d, "createdAt"),
                        FirestoreSupport.getInstant(d, "updatedAt")
                ))
                .max(Comparator.comparing(PropertyVerification::updatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(PropertyVerification::createdAt, Comparator.nullsLast(Comparator.naturalOrder())));

        return new PropertySummaryRow(
                property,
                ownerUserId,
                seller.map(SellerProfile::displayName).orElse(null),
                owner.map(User::fullName).orElse("Unknown"),
                seller.map(SellerProfile::sellerType).orElse(SellerType.OWNER),
                seller.map(SellerProfile::verificationStatus).orElse(VerificationStatus.NOT_SUBMITTED),
                owner.map(User::accountStatus).orElse(AccountStatus.SUSPENDED),
                primaryImageId,
                latestVerif.map(PropertyVerification::verificationStatus).orElse(null),
                latestVerif.map(PropertyVerification::inspectionRequired).orElse(false)
        );
    }

    private void save(Property p) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", p.id().toString());
        data.put("sellerId", p.sellerId().toString());
        data.put("title", p.title());
        data.put("description", p.description());
        data.put("propertyType", p.propertyType().name());
        data.put("listingType", p.listingType().name());
        data.put("price", FirestoreSupport.decimalToString(p.price()));
        data.put("priceNum", FirestoreSupport.decimalToDouble(p.price()));
        data.put("currency", p.currency());
        data.put("bedrooms", p.bedrooms());
        data.put("bathrooms", p.bathrooms());
        data.put("areaSize", FirestoreSupport.decimalToString(p.areaSize()));
        data.put("areaSizeNum", FirestoreSupport.decimalToDouble(p.areaSize()));
        data.put("areaUnit", p.areaUnit());
        data.put("landSize", FirestoreSupport.decimalToString(p.landSize()));
        data.put("buildingSize", FirestoreSupport.decimalToString(p.buildingSize()));
        data.put("country", p.country());
        data.put("region", p.region());
        data.put("city", p.city());
        data.put("cityLower", p.city() == null ? null : p.city().trim().toLowerCase(Locale.ROOT));
        data.put("subCity", p.subCity());
        data.put("neighborhood", p.neighborhood());
        data.put("addressDetails", p.addressDetails());
        data.put("latitude", FirestoreSupport.decimalToString(p.latitude()));
        data.put("longitude", FirestoreSupport.decimalToString(p.longitude()));
        data.put("videoUrl", p.videoUrl());
        data.put("listingStatus", p.listingStatus().name());
        data.put("createdAt", FirestoreSupport.toTimestamp(p.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(p.updatedAt()));
        FirestoreSupport.await(firestore.collection(COLLECTION).document(p.id().toString()).set(data));
    }

    private void deleteWhere(String collection, String field, String value) {
        for (QueryDocumentSnapshot d : FirestoreSupport.fetchAll(
                firestore.collection(collection).whereEqualTo(field, value))) {
            FirestoreSupport.await(d.getReference().delete());
        }
    }

    private Property map(DocumentSnapshot doc) {
        return new Property(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "sellerId"),
                doc.getString("title"),
                doc.getString("description"),
                PropertyType.valueOf(doc.getString("propertyType")),
                ListingType.valueOf(doc.getString("listingType")),
                FirestoreSupport.getBigDecimal(doc, "price"),
                doc.getString("currency"),
                FirestoreSupport.getInteger(doc, "bedrooms"),
                FirestoreSupport.getInteger(doc, "bathrooms"),
                FirestoreSupport.getBigDecimal(doc, "areaSize"),
                doc.getString("areaUnit"),
                FirestoreSupport.getBigDecimal(doc, "landSize"),
                FirestoreSupport.getBigDecimal(doc, "buildingSize"),
                doc.getString("country"),
                doc.getString("region"),
                doc.getString("city"),
                doc.getString("subCity"),
                doc.getString("neighborhood"),
                doc.getString("addressDetails"),
                FirestoreSupport.getBigDecimal(doc, "latitude"),
                FirestoreSupport.getBigDecimal(doc, "longitude"),
                doc.getString("videoUrl"),
                ListingStatus.valueOf(doc.getString("listingStatus")),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }
}
