# BetNet — Website Improvement Audit (Phase 1)

**Date:** 2026-12-25  
**Scope:** Full-stack audit of the existing React + Vite frontend (`Bet_Net-main/frontend`) and Java Spring Boot backend (`Bet_Net-main/backend`) prior to Phase 2–10 improvements.

---

## 1. Existing Architecture & Route Inventory

### Frontend (`frontend/src/App.jsx`)
- **Framework & Tooling:** React 18+, React Router (`BrowserRouter`), Vite (`vite.config.js`), Leaflet (`leaflet/dist/leaflet.css`), Lucide icons.
- **Global Contexts:** `LanguageProvider` (`EN` / `አማ`), `AuthProvider`.
- **Public Routes:**
  - `/` (`HomePage`), `/properties` (`PropertyListPage`), `/properties/:id` (`PropertyDetailPage`)
  - `/sellers/:userId` (`PublicSellerPage`), `/subscriptions/plans` (`PlansPage`)
  - `/for-sellers` (`ForSellersPage`), `/for-buyers` (`ForBuyersPage`), `/about` (`AboutPage`), `/how-it-works` (`ForBuyersPage`)
  - `/contact` (`ContactPage`), `/faq` (`FaqPage`), `/terms` (`TermsPage`), `/privacy` (`PrivacyPage`)
  - `/agreements/:type` (`AgreementViewerPage`)
- **Auth Routes:** `/login`, `/register`, `/verify-email`, `/forgot-password`, `/reset-password`, `/access-denied`
- **Buyer & Shared Authenticated Routes:** `/dashboard`, `/profile`, `/favorites`, `/inquiries`, `/messages`, `/appointments`, `/notifications`, `/reports/new`, `/transactions/:id`
- **Seller Studio Routes:** `/seller/onboarding`, `/seller/verification`, `/seller/properties`, `/seller/properties/new`, `/seller/properties/:id/edit`, `/seller/sales`, `/subscriptions/my`, `/payments/checkout`, `/payments/history`
- **Inspector & Admin Routes:** `/inspector/inspections`, `/admin`, `/admin/users`, `/admin/sellers`, `/admin/properties`, `/admin/verifications`, `/admin/verifications/:verificationId/communication`, `/admin/inspections`, `/admin/subscriptions`, `/admin/payments`, `/admin/transactions`, `/admin/reports`, `/admin/engagement`, `/admin/audit-logs`

### Backend (`backend/src/main/java/com/realestate/presentation/api/`)
- 18 REST controllers under `/api/v1/*`: `AuthApiController`, `UserApiController`, `PropertyApiController`, `FavoriteApiController`, `InquiryAndConversationApiController`, `AppointmentApiController`, `NotificationApiController`, `ReportApiController`, `SellerVerificationApiController`, `PropertyVerificationApiController`, `InspectionApiController`, `SubscriptionApiController`, `PaymentApiController`, `SaleTransactionApiController`, `AgreementApiController`, `LandAdminCommunicationApiController`, `AdminUserApiController`, `AdminOperationsApiController`.
- **Security (`SecurityConfig.java`):** Spring Security session-based auth, BCrypt(12), Cookie CSRF (`CookieCsrfTokenRepository.withHttpOnlyFalse()`), CORS (`app.cors.allowed-origins`), CSP headers, role/permission checks (`ADMIN`, `SELLER`, `INSPECTOR`, `PERM_REVIEW_SELLER`, `PERM_REVIEW_PROPERTY`).

---

## 2. Root Causes of Floating & Unstable Layout

Inspection of `frontend/src/styles/app.css`, `frontend/src/styles/tokens.css`, `frontend/src/components/Layout.jsx`, and `frontend/src/pages/PublicPages.jsx` identified the following concrete causes:

1. **Header Overflow & Wrapping Pressure (`Layout.jsx` + `app.css` lines 93–296):**
   - `.site-header` uses `position: fixed; top: 0; left: 0; right: 0; height: var(--header-height);` (`76px`).
   - On desktop widths between `1025px` and `1260px` (especially when authenticated with `Dashboard`, `Seller Studio`, `Admin`, `EN | አማ`, `Notifications`, `Sign Out`), `.nav-links` has `flex-wrap: nowrap` with `padding: 8px 16px` per link and no overflow handling, squeezing `.header-actions` and `.brand-link` inside the `1280px` container.
   - Adding a **Contact** link to the header without tightening spacing or collapsing/grouping authenticated workspace links will cause horizontal crowding on medium viewports (`1025px–1200px`).

2. **Two Competing Design Systems & Container Widths (`app.css`):**
   - Marketplace pages use `.container` (`max-width: 1280px`) and `Manrope` / `Inter`, while `/for-sellers`, `/for-buyers`, `/about` use `.marketing-container` (`max-width: 1200px`), `.mkt-section`, and `Poppins`.
   - `tokens.css` defines `--color-navy: #10233F`, `--color-gold: #C99A45`, while `app.css` hardcodes `#08182D`, `#D6A642`, `#0B1F4B`, `#F5B82E` in header and marketing sections.

3. **Sticky Map & Sidebar Height/Positioning Conflicts (`app.css` lines 694–703, 864–892):**
   - `.map-panel` on `/properties` uses `position: sticky; top: calc(var(--header-height) + var(--space-4)); height: calc(100vh - var(--header-height) - 48px);`. On short desktop viewports or when the filter card above is tall, `100vh` minus header leaves little room or causes awkward sticky jumps.
   - `.portal-sidebar` uses `position: sticky` without `max-height` or internal `overflow-y: auto`; when `isAdmin` or `isSeller` is true, the sidebar has 15–20 links that can exceed viewport height and clip or push scrolling awkwardly.

4. **Card & Media Layout Shifts / Inconsistent Sizing (`PublicPages.jsx`, `PropertyCard.jsx`, `app.css` lines 511–570):**
   - `PropertyCard` `.property-card-media` has `aspect-ratio: 16 / 10` without explicit `width`/`height` attributes on `<img>` or a skeleton/background state while loading.
   - `PropertyCard` titles (`<Link>`) have no `line-clamp` or consistent min-height, and long neighborhood/sub-city/city strings can push card heights unevenly in `.grid-3` and `.grid-2`.
   - `HomePage` uses inline `gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))'` on `DESTINATIONS` and `PROPERTY_TYPES` instead of standardized responsive grid classes, and mixes `marginTop`/`paddingTop: 0` inline overrides.

5. **Featured Plan Card Transform (`app.css` lines 1344–1347):**
   - `.mkt-plan-card.featured` uses `transform: translateY(-8px)` with an absolute `top: -13px` badge, which can visually collide with the section heading padding on narrower tablet viewports before the `1024px` breakpoint disables it.

6. **Footer Inconsistencies (`Layout.jsx` lines 142–177):**
   - Footer currently says *"Zero sales commission"* (`© 2026 Bet Net Real Estate Marketplace. Zero sales commission.`), which contradicts the implemented **2% Buyer + 2% Seller Commission** transaction system.
   - Missing structured **For Buyers**, **For Sellers**, **Legal** (including Buyer/Seller Commission Agreements), and **Contact** sections required in Phase 5.

---

## 3. Search Experience Audit (`PublicPages.jsx` + `PropertyApiController.java` + `PropertySearchMatcher.java`)

### What Already Exists
- **Backend:** `GET /api/v1/properties` supports `query`, `city`, `propertyType`, `listingType`, `minPrice`, `maxPrice`, `bedrooms`, `bathrooms`, `minArea`, `sort` (`newest`, `price_asc`, `price_desc`, `area_desc`), `page`, `size`.
- **Typo Tolerance & Ranking (`PropertySearchMatcher.java`):** Already implements alias expansion (`addis` -> `addis ababa`, `megengana` -> `megenagna`, `apartmnt` -> `apartment`, etc.), tokenization, and relevance scoring.
- **Suggestions Endpoint:** `GET /api/v1/properties/suggestions?q=...&limit=8` already exists and returns `locations`, `titles`, `propertyTypes`, and `didYouMean`, **but it is not wired into the frontend UI yet** (`PublicPages.jsx` never calls `propertyApi.suggestions()`).

### Gaps Found
1. **No Live Autocomplete / Suggestions Dropdown:** Neither `HomePage` nor `PropertyListPage` shows typing suggestions, keyboard navigation (`ArrowUp`, `ArrowDown`, `Enter`, `Escape`), or "Did you mean" recovery.
2. **Overwhelming Initial Filter Grid on `/properties`:** All 9 inputs/selects/buttons are dumped into one flat `.grid-4` card instead of a clean primary search bar + expandable **Advanced Filters** panel.
3. **HomePage Search Validation Bug Risk:** `HomePage` search bar validates `city` with `validateLocation` and shows a red banner, but lacks location suggestions and clear filter reset.
4. **Missing Missing/Extra Spelling Aliases:** `PropertySearchMatcher.java` does not yet include `debre birhan` / `debre berhan`, `debrebrhan`, `hous`, `appartmant`, `bole`, `cmc` normalization aliases explicitly requested.
5. **No `FOR_SALE`-only / `FOR_RENT` consistency check & Filter Persistence:** Returning from `/properties/:id` via back navigation works via URL query params, but there is no visible active-filter chip summary or easy one-click filter clear when 0 results appear.

---

## 4. Header, Footer & Contact Functionality Audit

1. **Header (`Layout.jsx`):**
   - **Missing `Contact` link** in the primary navigation.
   - When logged in, `Header` renders extra top-level links (`Dashboard`, `Seller Studio`, `Inspector`, `Admin`) + `Notifications` + `Sign Out` in the same horizontal bar, instead of a clean **User Profile Menu** dropdown + role links.
2. **Footer (`Layout.jsx`):**
   - Only 3 link columns (`Marketplace`, `Company`, `Legal`) instead of the required 5-part structure (`Company`, `For Buyers`, `For Sellers`, `Legal` with Buyer/Seller Commission Agreements, and `Contact` with configured details/placeholders + social links).
   - Outdated *"Zero sales commission"* copy.
3. **Contact Page (`GuidePages.jsx` lines 354–384):**
   - Currently static informational cards only (`support@betnet.et` placeholder, `Addis Ababa` placeholder, link to `/reports/new`).
   - **Missing:** Interactive Contact Us form (Subject, Name, Email, Message), frontend/backend validation, rate limiting / spam protection, Firestore/in-memory persistence (`contactSubmissions`), authenticated user association, and Admin review UI.

---

## 5. Homepage, Public Pages, Dashboards, Performance, SEO & Security Audit

1. **Homepage (`PublicPages.jsx`):**
   - Has Hero, Explore by City, Browse by Type, Latest Listings, How Bet Net Works, For Buyers/Sellers cards, and Seller CTA.
   - **Gaps:** No Subscription Plans overview or FAQ preview section, no Contact/Support section, `heroSubtitle` still says *"zero sales commission"*, and `HomePage` uses hardcoded `DESTINATIONS` rather than reflecting real available cities/counts or linking clearly with clean UI.
2. **Property Detail (`PropertyDetailPage.jsx`):**
   - Contact Seller card was recently updated with Subject, Message, Submit Inquiry (triggers Buyer Commission Agreement modal), Contact BetNet (`0979574804`), Show phone, and Book a tour.
   - Verify `SOLD` property handling disables inquiries/purchase requests cleanly and displays a clear `SOLD` notice.
3. **Dashboards & Forms (`AccountPages.jsx`, `SellerPages.jsx`, `AdminPages.jsx`):**
   - All core pages exist, but need verification for consistent empty states, loading/disabled submit states, and adding Admin Contact Messages review if needed.
4. **Performance & SEO (`index.html`, `App.jsx`, `vite.config.js`):**
   - `index.html` lacks `<meta name="description">` and per-route document `<title>` updates.
   - All routes in `App.jsx` are eagerly imported in one bundle; lazy loading (`React.lazy` + `Suspense`) for Seller/Inspector/Admin/Agreement pages will split the initial public bundle cleanly.
5. **Security (`SecurityConfig.java`):**
   - Must add `POST /api/v1/contact` as `.permitAll()` (with input validation + rate limiting) and `GET/PATCH /api/v1/admin/contact-messages/**` restricted to `ADMIN`.

---

## 6. Phased Execution Plan (Phases 2–10)

- **Phase 2 (Layout Stability):** Unify container/spacing rules in `app.css`, fix header crowding with an authenticated user dropdown menu, cap sticky sidebar/map heights cleanly, add `line-clamp` and stable image aspect ratios on `PropertyCard`, and fix `.mkt-plan-card.featured` spacing.
- **Phase 3 (Smart Search):** Build a reusable `SmartSearchBar` component with debounced `propertyApi.suggestions()`, keyboard navigation (`ArrowUp`/`ArrowDown`/`Enter`/`Escape`), expandable Advanced Filters panel, active filter chips, and expand `PropertySearchMatcher.java` typo aliases (`Debre Birhan`/`Debre Berhan`, `appartmant`, `hous`, etc.).
- **Phase 4 (Header, Footer & Contact):** Add `Contact` to header & structured 5-column footer, update outdated "zero commission" copy, implement `ContactMessage` backend entity/repository/service/controller + rate limiting + Admin review tab, and build the interactive validated `ContactPage` form.
- **Phase 5 (Homepage & Public Content):** Enhance `HomePage` (plans preview, FAQ preview, contact CTA, accurate commission copy) and verify `/for-buyers`, `/for-sellers`, `/about`, `/faq`, `/terms`, `/privacy`.
- **Phase 6 & 7 (Property Experience, Dashboards & Forms):** Audit `PropertyCard`, `PropertyDetailPage`, Buyer/Seller/Admin dashboards, empty states, and form submit states.
- **Phase 8 (Performance, Accessibility & SEO):** Add route-level `React.lazy` code splitting, per-page document titles & meta description, and accessibility checks (`aria-*`, focus states, labels).
- **Phase 9 & 10 (Testing & Final Report):** Run backend `mvn test`, frontend `npm run build`, live browser/API verification, update `graphify`, and produce `WEBSITE_IMPROVEMENT_REPORT.md`.
