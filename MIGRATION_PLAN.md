# Bet Net — React + Java Spring Boot + Firebase Migration Plan

This plan follows a **non-destructive, staged migration**: existing working code stays intact until its replacement is built and verified.

---

## Stage 0 — Baseline & Tooling Readiness
1. Verify **Java 25** (`C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot`) and **Apache Maven** availability in the shell.
2. Confirm baseline compilation of `backend/` before making code changes.

---

## Stage 1 — Persistence & Storage Abstraction (Zero Behavior Change)
1. Extract clean **Repository Interfaces** for all 19 repositories under `com.realestate.repository.*` without changing service business logic.
2. Extract a **`FileStorageService` interface** from `PrivateFileStorageService` (keeping `PrivateFileStorageService` as the `local` profile implementation while adding `FirebaseStorageService` for `firebase` profile/production).
3. Update `pom.xml` to add `com.google.firebase:firebase-admin` (without removing JDBC/Flyway yet so tests continue passing during transition).

---

## Stage 2 — Firestore & Firebase Storage Implementation
1. Design and document the Firestore data model in `FIRESTORE_DATABASE_DESIGN.md` (collections, subcollections, unique-constraint guard docs, composite indexes, and transaction patterns).
2. Implement `FirebaseConfig` (loading credentials securely via `GOOGLE_APPLICATION_CREDENTIALS` or `FIREBASE_CREDENTIALS_JSON` / Cloud Run ADC — never committed to Git).
3. Implement Firestore-backed repositories for all 19 repository interfaces, preserving:
   - UUID entity IDs and relationships.
   - Atomic transactions for registration, seller/property verification decisions, payment submission/verification, and subscription activation.
   - 7-day grace period, manual payment retry creating new records, and audit log immutability.
4. Implement `FirebaseStorageService` with strict magic-header + extension + 10 MB size validation, private bucket paths (`seller-docs/`, `property-docs/`, `property-images/`, `inspection-evidence/`, `payment-receipts/`), and backend-enforced authorization on downloads.
5. Update `BootstrapAdminInitializer` and `DemoSeedRunner` to work seamlessly against Firestore.

---

## Stage 3 — Backend API, CORS & Security Hardening
1. Configure `CorsConfigurationSource` in `SecurityConfig` driven by `BETNET_CORS_ALLOWED_ORIGINS` (supporting `http://localhost:5173` in dev and Firebase Hosting URL in prod, with `allowCredentials = true`).
2. Verify all endpoints needed by React (public marketplace, auth, buyer, seller, inspector, admin) return consistent JSON (`ApiResponse`, `PagedResponse`, `ApiErrorResponse`).
3. Ensure cookie settings (`SameSite`, `Secure` in prod) work cleanly across React + Spring Boot.

---

## Stage 4 — React + Vite Frontend (`frontend/`)
1. Scaffold `frontend/` with **React + Vite + React Router**.
2. Port `tokens.css`, typography (`Manrope`, `Inter`), and Bet Net visual assets (`bet-net-logo.jpg`, `images/home/*`, etc.) into `frontend/src/styles/` and `frontend/public/`.
3. Build organized API client modules (`frontend/src/api/*`) with automatic CSRF (`X-XSRF-TOKEN`) and `credentials: 'include'` session handling.
4. Implement Auth Context, `ProtectedRoute` / `RoleRoute`, and shared layout components (`Header`, `Footer`, `DashboardSidebar`, `PropertyCard`, `StatusBadge`, `LoadingState`, `EmptyState`, `ErrorBanner`).
5. Implement all pages with full backend integration:
   - Public: Home, Property Search/List, Property Detail, Public Seller Profile, Subscription Plans, Info pages (`About`, `How It Works`, `Contact`, `FAQ`, `Terms`, `Privacy`).
   - Auth: Login, Register, Verify Email, Forgot/Reset Password, Access Denied.
   - Buyer/Shared: Dashboard Overview, Profile & Password, Favorites, Inquiries, Messages Inbox, Appointments, Notifications, Report Submission.
   - Seller: Onboarding, Seller Verification & Documents, My Properties, Property Create/Edit + Media/Docs, My Subscription, Checkout & Payment History.
   - Inspector: Assigned Inspections & Inspection Report Submission.
   - Admin: Dashboard KPIs, Users & Roles, Seller Verifications, Properties, Property Verifications, Inspections, Subscriptions & Plans, Payments & Bank Config, Reports, Engagement Overview, Audit Logs.

---

## Stage 5 — Verification & End-to-End Testing
1. Run backend unit & integration tests (mocked/emulator or test profile) and verify `mvn test`.
2. Run React production build (`npm run build`) and verify zero lint/build errors.
3. Verify end-to-end workflows (registration, email verification, login, seller verification, property submission/inspection/approval/publication, subscription + manual payment, inquiries, messaging, appointments).

---

## Stage 6 — Remove Desktop & Obsolete Technologies
Only **after** Stage 5 passes:
1. Remove `desktop/` module and remove `<module>desktop</module>` from root `pom.xml`.
2. Remove Thymeleaf (`presentation/web/`, `resources/templates/`, `spring-boot-starter-thymeleaf`, `thymeleaf-extras-springsecurity6`).
3. Remove MySQL, Spring JDBC, Flyway (`spring-boot-starter-jdbc`, `spring-boot-starter-flyway`, `flyway-mysql`, `mysql-connector-j`, `resources/db/migration/`, `JdbcSupport`, JDBC repositories).
4. Remove unused static web scripts/templates and re-run full `mvn test` and `npm run build` to confirm a clean, web-only build.

---

## Stage 7 — Deployment Configuration & Documentation
1. Add `backend/Dockerfile` for Google Cloud Run.
2. Add `firebase.json` (Firebase Hosting + optional `/api/**` Cloud Run rewrite), `firestore.rules`, `firestore.indexes.json`, and `storage.rules`.
3. Create/update all required documentation: `README.md`, `FIRESTORE_DATABASE_DESIGN.md`, `API_DESIGN.md`, `TECH_STACK.md`, `TESTING_PLAN.md`, `DEPLOYMENT_GUIDE.md`, and `.env.example`.
