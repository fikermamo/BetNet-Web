# Bet Net — Migration Audit

**Audit Date:** December 24, 2026  
**Scope:** Read-only repository inspection prior to migrating from Thymeleaf + MySQL/JDBC + Local Storage + JavaFX Desktop to **React (Vite) + Java Spring Boot + Firebase Cloud Firestore + Firebase Storage**.

---

## 1. Existing Architecture

Bet Net is currently structured as a two-module Apache Maven project (`com.realestate:bet-net-marketplace:0.1.0-SNAPSHOT`) targeting **Java 25** and **Spring Boot 4.1.3**:

- **`backend/` (`bet-net-backend`)**: Modular monolith serving both:
  1. Server-rendered HTML pages via **Thymeleaf** (`presentation/web/`, 10 controllers + `GlobalViewModelAdvice`, 52 `.html` templates).
  2. Versioned JSON REST APIs under `/api/v1/**` (`presentation/api/`, 15 controllers).
  3. **Spring Security** session-based authentication (`HttpSessionSecurityContextRepository`, `BCryptPasswordEncoder(12)`, `CookieCsrfTokenRepository.withHttpOnlyFalse()`, CSP/frame/referrer headers, method security `@EnableMethodSecurity`, and `AuthRateLimiter`).
  4. **Spring JDBC (`JdbcTemplate`) + Flyway + MySQL 8** persistence (`repository/`, 19 concrete repository classes + `JdbcSupport`, 10 SQL migrations `V1`–`V10`).
  5. **Local filesystem private storage** (`PrivateFileStorageService` storing files under `BETNET_PRIVATE_STORAGE_DIR` / `./storage/private` with magic-header validation and 10 MB limit).
  6. **SMTP Email** (`spring-boot-starter-mail`) for email verification and password reset notifications.
- **`desktop/` (`bet-net-desktop`)**: Standalone **JavaFX 25 (`25.0.5.1`)** client communicating strictly with `backend` over HTTP/JSON via `BackendApiClient` (28 FXML views, 28 controllers, `admin-tokens.css`, `admin-components.css`).

---

## 2. Existing Features and Implementation Status

| Feature Area | Implementation Status | Key Backend Components |
| :--- | :--- | :--- |
| **Authentication & Account Security** | Implemented | `AuthApiController`, `AuthWebController`, `AuthService`, `CredentialValidator`, `AuthRateLimiter`, `MarketplaceUserDetailsService`, `EmailVerificationNotifier`, `PasswordResetNotifier` |
| **Users, Roles & Admin Permissions** | Implemented | `UserApiController`, `AdminUserApiController`, `UserService`, `RoleRepository`, `BootstrapAdminInitializer` |
| **Seller Onboarding & Verification** | Implemented | `SellerVerificationApiController`, `SellerService`, `SellerProfileRepository`, `SellerDocumentRepository`, `SellerVerificationHistoryRepository` |
| **Property Listings & Search** | Implemented | `PropertyApiController`, `PropertyService`, `PropertySearchMatcher`, `PropertyRepository`, `PropertyMediaRepository` |
| **Property Verification & Inspections** | Implemented | `PropertyVerificationApiController`, `InspectionApiController`, `PropertyVerificationService`, `InspectionService`, `PropertyVerificationRepository`, `PropertyInspectionRepository` |
| **Favorites** | Implemented | `FavoriteApiController`, `FavoriteService`, `FavoriteRepository` |
| **Subscriptions & 7-Day Grace Period** | Implemented | `SubscriptionApiController`, `SubscriptionService` (`@Primary` `SubscriptionEligibilityPort`), `SubscriptionPlanRepository`, `SubscriptionRepository` |
| **Manual Bank / Telebirr Payments** | Implemented | `PaymentApiController`, `PaymentService`, `BankAccountConfigRepository`, `PaymentRepository`, `SandboxTestPaymentGateway` |
| **Inquiries & Messaging** | Implemented | `InquiryAndConversationApiController`, `InquiryService`, `InquiryConversationRepository` |
| **Viewing Appointments** | Implemented | `AppointmentApiController`, `AppointmentService`, `AppointmentRepository` |
| **Notifications** | Implemented | `NotificationApiController`, `NotificationService`, `NotificationRepository` |
| **Reports & Moderation** | Implemented | `ReportApiController`, `ReportService`, `ReportRepository` |
| **Admin Dashboard & Audit Logs** | Implemented | `AdminOperationsApiController`, `AdminDashboardService`, `AuditService`, `AuditLogRepository` |
| **Dev Sample Data Seeding** | Implemented (`dev` profile) | `DemoSeedRunner` (seeds demo seller + 18 Ethiopian property listings using `demo-media/`) |

---

## 3. Existing API Endpoint Inventory

All REST endpoints return `ApiResponse<T>`, `PagedResponse<T>`, or `ApiErrorResponse` under `/api/v1`:

- **Auth (`/api/v1/auth` — `AuthApiController`)**: `GET /csrf`, `POST /register`, `POST /verify-email`, `POST /resend-verification`, `POST /login`, `POST /logout`, `GET /me`, `POST /forgot-password`, `POST /reset-password`.
- **Users (`/api/v1/users` — `UserApiController`)**: `GET /me`, `PATCH /me`, `POST /me/change-password`, `GET /{userId}`, `POST /me/become-seller`, `POST /me/seller-profile`, `GET /me/seller-profile`, `PATCH /me/seller-profile`.
- **Seller Verifications (`/api/v1/seller-verifications` — `SellerVerificationApiController`)**: `GET /requirements`, `GET /me/requirements`, `POST /submit`, `GET /me/history`, `POST /documents`, `PUT /documents/{documentId}`, `DELETE /documents/{documentId}`, `GET /me`, `GET /me/documents`, `GET /documents/{documentId}/download`, `GET /admin/pending`, `GET /{sellerId}`, `PATCH /{sellerId}/decision`.
- **Properties (`/api/v1/properties` — `PropertyApiController`)**: `GET ""`, `GET /suggestions`, `GET /{propertyId}`, `GET /{propertyId}/similar`, `GET /sellers/{userId}`, `GET /seller-stats`, `GET /images/{imageId}/file`, `POST ""`, `GET /my-listings`, `GET /my-listings/{propertyId}`, `PUT /{propertyId}`, `DELETE /{propertyId}`, `POST /{propertyId}/submit`, `PATCH /{propertyId}/status`, `POST /{propertyId}/images`, `DELETE /images/{imageId}`, `PATCH /images/reorder`, `POST /{propertyId}/documents`, `GET /documents/{documentId}/download`.
- **Property Verifications (`/api/v1/property-verifications` — `PropertyVerificationApiController`)**: `GET /admin/pending`, `GET /admin/properties`, `GET /admin/properties/{propertyId}`, `PATCH /admin/properties/{propertyId}/status`, `GET /{verificationId}`, `PATCH /{verificationId}/decision`, `POST /{propertyId}/request-information`.
- **Inspections (`/api/v1/inspections` — `InspectionApiController`)**: `GET /my-assignments`, `GET /admin`, `POST ""`, `GET /{inspectionId}`, `PATCH /{inspectionId}/schedule`, `POST /{inspectionId}/report` (JSON & multipart), `GET /{inspectionId}/report`, `GET /{inspectionId}/evidence/{index}`.
- **Favorites (`/api/v1/favorites` — `FavoriteApiController`)**: `GET ""`, `POST /{propertyId}`, `DELETE /{propertyId}`.
- **Subscriptions (`/api/v1/subscriptions` — `SubscriptionApiController`)**: `GET /plans`, `POST ""`, `GET /me`, `GET /me/history`, `POST /{subscriptionId}/renew`, `POST /{subscriptionId}/cancel`.
- **Payments (`/api/v1/payments` — `PaymentApiController`)**: `GET /bank-account`, `POST /initiate`, `POST /{paymentId}/submit` (multipart), `POST /{paymentId}/retry`, `GET /{paymentId}`, `GET /{paymentId}/receipt`, `GET /me/history`.
- **Inquiries & Conversations (`/api/v1` — `InquiryAndConversationApiController`)**: `POST /inquiries`, `GET /inquiries/my`, `GET /inquiries/{inquiryId}`, `PATCH /inquiries/{inquiryId}/status`, `GET /conversations`, `GET /conversations/{conversationId}`, `GET /conversations/{conversationId}/messages`, `POST /conversations/{conversationId}/messages`, `PATCH /conversations/{conversationId}/messages/{messageId}/read`.
- **Appointments (`/api/v1/appointments` — `AppointmentApiController`)**: `POST ""`, `GET /my`, `GET /{appointmentId}`, `PATCH /{appointmentId}/respond`, `PATCH /{appointmentId}/cancel`, `PATCH /{appointmentId}/complete`.
- **Notifications (`/api/v1/notifications` — `NotificationApiController`)**: `GET ""`, `GET /unread-count`, `PATCH /{notificationId}/read`, `PATCH /read-all`.
- **Reports (`/api/v1/reports` — `ReportApiController`)**: `POST ""`.
- **Admin Operations & Users (`/api/v1/admin` — `AdminOperationsApiController`, `AdminUserApiController`)**: `GET /dashboard`, `GET /plans`, `POST /plans`, `PUT /plans/{planId}`, `GET /subscriptions`, `GET /payments`, `POST /payments/{paymentId}/verify`, `POST /payments/{paymentId}/reject`, `GET /bank-account`, `PUT /bank-account`, `GET /reports`, `PATCH /reports/{reportId}/resolve`, `GET /inquiries`, `GET /appointments`, `GET /notifications`, `GET /users`, `PATCH /users/{userId}/status`, `POST /users/{userId}/roles`, `DELETE /users/{userId}/roles/{roleName}`, `GET /audit-logs`.

---

## 4. Existing Database Tables and Relationships (MySQL Flyway `V1`–`V10`)

| Domain | Tables | Key Relationships |
| :--- | :--- | :--- |
| **Identity & Audit (`V1`, `V7`, `V10`)** | `users`, `roles`, `user_roles`, `admin_permissions`, `role_permissions`, `password_reset_tokens`, `email_verification_tokens`, `audit_logs` | `user_roles` (M:N `users`↔`roles`), `role_permissions` (M:N `roles`↔`admin_permissions`), tokens & `audit_logs.actor_id` → `users.id` |
| **Seller Verification (`V2`, `V7`)** | `seller_profiles`, `seller_verification_documents`, `seller_verification_history` | `seller_profiles.user_id` → `users.id`; docs & history → `seller_profiles.id` |
| **Properties & Favorites (`V3`)** | `properties`, `property_images`, `property_documents`, `favorites` | `properties.seller_id` → `seller_profiles.id`; images/docs/favorites → `properties.id` (`ON DELETE CASCADE`); `favorites.buyer_id` → `users.id` |
| **Property Verification (`V4`)** | `property_verifications`, `property_inspections` | Both → `properties.id` (`ON DELETE CASCADE`); `reviewer_id`/`inspector_id` → `users.id` |
| **Subscriptions & Payments (`V5`, `V8`, `V9`)** | `subscription_plans`, `subscriptions`, `payments`, `payment_events`, `bank_account_configs` | `subscriptions` → `seller_profiles.id` + `subscription_plans.id`; `payments` → `seller_profiles.id` + `subscriptions.id`; `payment_events` → `payments.id` |
| **Engagement & Moderation (`V6`)** | `inquiries`, `conversations`, `messages`, `appointments`, `notifications`, `reports` | `inquiries` → `users` + `seller_profiles` + `properties`; `conversations` + `appointments` → `inquiries`; `messages` → `conversations` + `users`; `notifications` → `users`; `reports` → `users` + `properties` |

Seeded plans in `V5`:
- `Starter Free` (`0.00 ETB`, `FREE`, `1` active listing)
- `Growth Monthly` (`1500.00 ETB`, `MONTHLY`, `10` active listings)
- `Agency Annual` (`15000.00 ETB`, `ANNUAL`, `50` active listings)

---

## 5. Existing Frontend Pages (Thymeleaf) & Static Assets

- **52 Thymeleaf templates** under `backend/src/main/resources/templates/`:
  - Public: `index.html`, `properties/list.html`, `properties/detail.html`, `seller/public-profile.html`, `subscriptions/plans.html`, `info/{about,contact,faq,how-it-works,privacy,terms}.html`
  - Auth: `auth/{login,register,verify-email,forgot-password,reset-password,access-denied}.html`
  - Authenticated Account/Buyer: `dashboard/overview.html`, `account/{profile,favorites}.html`, `inquiries/list.html`, `messages/inbox.html`, `appointments/list.html`, `notifications/list.html`, `reports/submit.html`
  - Seller: `seller/{onboarding,verification,properties,property-form}.html`, `subscriptions/my-subscription.html`, `payments/{checkout,history}.html`
  - Inspector: `inspector/{inspections,detail}.html`
  - Admin: `admin/{dashboard,users,sellers,seller-detail,properties,verifications,verification-detail,inspections,subscriptions,payments,reports,engagement,audit-logs}.html`
  - Shared fragments: `fragments/{head,header,footer,property-card,seller-sidebar,admin-sidebar}.html`
- **Design System & Assets**: `static/css/tokens.css` (Navy `#10233F`, Deep Navy `#09172B`, Blue `#2563EB`, Gold `#C99A45`, Ivory `#F7F6F2`, `Manrope` + `Inter`), `static/css/app.css`, `static/js/app.js`, `static/images/**`, `demo-media/**`.

---

## 6. Existing Desktop Functionality (`desktop/`)

- JavaFX 25 application (`DesktopApplication`) with 28 FXML screens and controllers covering public browse, auth portal, buyer favorites, seller onboarding/verification/properties/subscriptions, messaging/appointments/notifications, inspector portal, and full admin portal (`admin-dashboard`, `user-management`, `seller-verification`, `property-management`, `property-verification`, `inspection-management`, `subscription-payment-management`, `engagement-moderation`, `audit-logs`).
- Communicates exclusively via `BackendApiClient` against `/api/v1/**` using session cookies + CSRF.
- Will be retired and removed once React + REST API parity is verified.

---

## 7. Reusable Components

1. **All 15 REST API Controllers** (`/api/v1/**`) and **DTOs** (`presentation/dto/*`) — already structured for JSON + pagination + validation.
2. **All Domain Entities, Enums, and Business Services** (`service/*`, `domain/*`) — contain all Bet Net business rules (7-day grace period, manual payment verification + retry creating new records, separate seller/property verification, inspector findings vs admin decision, publication eligibility checks, no auto-renewal, no sales commission).
3. **Spring Security & Rate Limiting** (`SecurityConfig`, `AuthenticatedUser`, `AuthRateLimiter`, `MarketplaceUserDetailsService`).
4. **Design Tokens & Visual Assets** (`tokens.css`, `images/`, `demo-media/`).

---

## 8. Required Changes

1. **Persistence Abstraction & Firestore Implementation**:
   - Extract interfaces from the 19 concrete `repository/` classes so services remain decoupled from persistence.
   - Implement Firestore-backed repositories using the official `com.google.firebase:firebase-admin` SDK, preserving UUIDs, uniqueness constraints (via Firestore transactions/lookup docs), pagination, and audit/payment history.
2. **Storage Abstraction & Firebase Storage Implementation**:
   - Introduce a `FileStorageService` interface (replacing direct disk coupling in `PrivateFileStorageService`) and implement `FirebaseStorageService` for property images, seller docs, property docs, inspection evidence, and payment receipts, keeping private docs non-public and served/authorized through backend endpoints.
3. **Web/API & Security Adaptation**:
   - Add CORS configuration for React (`http://localhost:5173` in dev, Firebase Hosting domain in prod) with `allowCredentials = true` for session cookies + `X-XSRF-TOKEN` CSRF header.
   - Ensure every admin/inspector/user capability needed by React is exposed via `/api/v1/**` (verified: already nearly 100% covered!).
4. **React + Vite Frontend (`frontend/`)**:
   - Build a complete React + Vite SPA matching `tokens.css` and Bet Net's visual identity, covering all 52 Thymeleaf views and all admin/inspector/seller/buyer flows.
5. **Cleanup & Deployment**:
   - Remove `desktop/`, Thymeleaf templates/controllers/dependencies, MySQL/JDBC/Flyway dependencies & SQL migrations after verification.
   - Add `Dockerfile` (Cloud Run), `firebase.json` (Firebase Hosting), `firestore.rules`, `storage.rules`, and deployment docs.

---

## 9. Migration Risks & Mitigations

| Risk | Mitigation |
| :--- | :--- |
| **NoSQL Uniqueness & Transactions** (e.g., unique email, unique `bank_transaction_id`, listing-limit checks) | Use Firestore `@Transactional` / `Firestore.runTransaction(...)` with deterministic lookup/index documents (e.g., `unique_emails/{hash}`, `unique_bank_tx/{txId}`). |
| **Multi-field Filtering & Pagination** in `PropertyRepository` | Maintain normalized filter fields on `properties` documents, composite Firestore indexes (`firestore.indexes.json`), and cursor/page-based query strategies. |
| **Cross-Origin Session + CSRF Cookies** between Firebase Hosting and Cloud Run | Configure explicit CORS origins (`allowCredentials(true)`), `SameSite=None; Secure` session/CSRF cookies in HTTPS production (or Firebase Hosting `/api/**` rewrite to Cloud Run for same-origin!). |
| **Local Maven / JDK Environment** | `mvn` is not in default `PATH` on this machine, while JDK 25 exists at `C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot`. Configure `JAVA_HOME` / `mvn` before running build stages. |
| **Private Document Access** | Keep Firebase Storage bucket private (`allow read, write: if false;` in `storage.rules` for direct client access) and stream/authorize downloads through the Spring Boot backend. |
