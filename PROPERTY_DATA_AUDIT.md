# BetNet — Property Data & Sale-Only Audit (`PROPERTY_DATA_AUDIT.md`)

**Date:** 2026-12-25  
**Scope:** End-to-end audit of property data flow across Firestore (`FirestorePropertyRepository`), Java DTOs (`PropertyDtos`), Services (`PropertyService`, `DemoSeedRunner`), and React UI (`PropertyCard`, `PropertyDetailPage`, `SellerPropertyFormPage`, `AdminPropertiesPage`, `SmartSearchBar`, `PublicPages`).

---

## 1. Root Causes of Missing & `UNKNOWN` Property Information

1. **Nested `PropertyDetailView.summary` vs Flat Frontend Access:**
   - Backend `GET /api/v1/properties/{id}` and `GET /api/v1/properties/my-listings/{id}` return `PropertyDetailView` (`PropertyDtos.java`), which nests core fields inside `summary: PropertyCardView`:
     - `summary.id`, `summary.sellerId`, `summary.ownerUserId`, `summary.sellerName`, `summary.sellerVerified`
     - `summary.title`, `summary.propertyType`, `summary.listingType`, `summary.price`, `summary.currency`
     - `summary.bedrooms`, `summary.bathrooms`, `summary.areaSize`, `summary.areaUnit`
     - `summary.city`, `summary.subCity`, `summary.neighborhood`
     - `summary.listingStatus`, `summary.verificationStatus`, `summary.inspectionRequired`
     - `summary.primaryImageId`, `summary.primaryImageUrl`
   - Top-level `PropertyDetailView` fields are `description`, `landSize`, `buildingSize`, `country`, `region`, `addressDetails`, `latitude`, `longitude`, `videoUrl`, `sellerType`, `images`, `documents`, `latestVerification`, `verificationHistory`.
   - **Bug in `PropertyDetailPage.jsx`:** Read `property.title`, `property.propertyType`, `property.listingType`, `property.listingStatus`, `property.price`, `property.bedrooms`, `property.bathrooms`, `property.areaSize`, `property.city`, `property.subCity`, `property.neighborhood`, `property.sellerName`, `property.ownerUserId`, and `property.latestVerificationStatus` directly at the top level instead of `property.summary.*` and `property.latestVerification?.verificationStatus`. Because those top-level keys were `undefined`, `StatusBadge` rendered **`UNKNOWN`**, `formatMoney` rendered **`—`**, and `latestVerificationStatus || 'APPROVED'` falsely showed `APPROVED`.
   - **Bug in `SellerPropertyFormPage` (`SellerPages.jsx`):** `loadDetail` read `p.title`, `p.propertyType`, `p.price`, `p.bedrooms`, `p.bathrooms`, `p.areaSize`, `p.city`, `p.subCity`, `p.neighborhood` instead of `p.summary.*`, causing edit mode to load blank/default values.
   - **Bug in `PropertyService.createDraft` (`SellerPages.jsx`):** On create, `PropertyDetailView` returns `res.data.summary.id`, whereas `SellerPropertyFormPage` navigated to `/seller/properties/${res.data.id}/edit` (`res.data.id` was `undefined`!).

2. **`PropertyCardView` Field Mismatch in `AdminPropertiesPage` (`AdminPages.jsx`):**
   - `AdminPropertiesPage` read `p.latestVerificationStatus || 'NOT_SUBMITTED'` instead of `p.verificationStatus || 'NOT_SUBMITTED'`.

3. **Rental (`FOR_RENT`) Functionality Still Present:**
   - `ListingType.FOR_RENT` exists in `ListingType.java`.
   - `SmartSearchBar.jsx` (`hero` & `marketplace`), `PublicPages.jsx`, `LanguageContext.jsx`, `UI.jsx`, and `SellerPropertyFormPage` (`SellerPages.jsx`) still expose `For Rent` / `FOR_RENT` options.
   - `DemoSeedRunner.java` seeds 1 `ListingType.FOR_RENT` property (`"Bole 24 Serviced 3-Bedroom Apartment for Rent"`).

---

## 2. Canonical Property Data Model

| Field | Type | Required | Validation | API Location (`Card` / `Detail`) | Frontend Display |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `UUID` | Yes | Server-generated UUID | `summary.id` / `card.id` | Route param `/properties/:id` |
| `title` | `String` | Yes | 3–140 chars, letters required, no digits-only | `summary.title` / `card.title` | Card & Detail heading |
| `propertyType` | `Enum` | Yes | `HOUSE \| APARTMENT \| TOWNHOUSE \| COMMERCIAL \| LAND` | `summary.propertyType` / `card.propertyType` | Formatted badge (never `UNKNOWN`) |
| `listingType` | `Enum` | Yes | `FOR_SALE` only (BetNet is Sale-Only) | `summary.listingType` / `card.listingType` | `FOR SALE` badge |
| `price` | `BigDecimal` | Yes | `> 0`, max 2 decimals | `summary.price` / `card.price` | Formatted ETB asking price + ETB/m² |
| `currency` | `String(3)` | Yes | `ETB` | `summary.currency` / `card.currency` | `ETB` |
| `bedrooms` | `Integer` | Optional | `0..50` | `summary.bedrooms` / `card.bedrooms` | Shown when provided, else `"Not provided"` / omitted |
| `bathrooms` | `Integer` | Optional | `0..50` | `summary.bathrooms` / `card.bathrooms` | Shown when provided, else `"Not provided"` / omitted |
| `areaSize` | `BigDecimal` | Yes | `> 0` and `<= 1,000,000` | `summary.areaSize` / `card.areaSize` | Floor area in `sqm` |
| `landSize` | `BigDecimal` | Optional | `>= 0` | `detail.landSize` | Shown in Detail characteristics if provided |
| `buildingSize` | `BigDecimal` | Optional | `>= 0` | `detail.buildingSize` | Shown in Detail characteristics if provided |
| `country` / `region` / `city` | `String` | Yes | Valid location letters & spaces | `detail.country`, `detail.region`, `summary.city` | Location line |
| `subCity` / `neighborhood` / `addressDetails` | `String` | Optional | Valid location / address | `summary.subCity`, `summary.neighborhood`, `detail.addressDetails` | Full location string |
| `latitude` / `longitude` | `BigDecimal` | Optional | Paired, Ethiopia bounds `lat 3..15.5, lng 32.5..48.5` | `summary.latitude`, `summary.longitude` | Interactive Leaflet pin |
| `description` | `String` | Yes | 10–4000 chars | `detail.description` | Full description |
| `listingStatus` | `Enum` | Yes | `DRAFT \| PENDING_REVIEW \| APPROVED \| PUBLISHED \| SOLD \| ...` | `summary.listingStatus` | Status badge |
| `verificationStatus` | `Enum` | Yes | `NOT_SUBMITTED \| PENDING \| APPROVED \| REJECTED \| ...` | `summary.verificationStatus` / `detail.latestVerification.verificationStatus` | Explicit Property Verification status |

---

## 3. Existing Data Repair Plan (Safe & Non-Destructive)
- **No Fabrication:** Missing optional fields (`bedrooms`, `bathrooms`, `landSize`, `buildingSize`, `subCity`, `neighborhood`) are never fabricated; the UI omits them or shows `"Not provided"`.
- **Illustrative Seed Data:** Convert the 1 illustrative `FOR_RENT` seed entry in `DemoSeedRunner.java` to a realistic `FOR_SALE` illustrative Bole apartment listing (or remove `FOR_RENT` usage) so all 10 published demo listings are `FOR_SALE` and preserve IDs/structure.
- **Backend Sale-Only Enforcement:** Reject `ListingType.FOR_RENT` (or any non-`FOR_SALE` listingType) in `PropertyService.createDraft` and `PropertyService.update` with `400 Bad Request`, while keeping `ListingType.FOR_RENT` deserializable only if needed for safe reading/flagging of legacy Firestore documents.
