# Bet Net — Real Estate Marketplace

**Bet Net** is a verification-first Ethiopian real estate marketplace web application built with **React (Vite)**, **Java 25 + Spring Boot 4**, **Firebase Cloud Firestore**, and **Firebase Cloud Storage**.

---

## Architecture

- **Frontend (`frontend/`)**: React 19 + Vite + React Router SPA with Bet Net's Navy/Gold/Blue/Ivory design system (`src/styles/tokens.css`, `src/styles/app.css`). Hosted on **Firebase Hosting**.
- **Backend (`backend/`)**: Java 25 Spring Boot REST API (`/api/v1/**`) with Spring Security (session cookies + CSRF `X-XSRF-TOKEN` + BCrypt(12) + RBAC), business rule enforcement, and Firebase Admin SDK integration. Hosted on **Google Cloud Run**.
- **Database & Storage**: **Firebase Cloud Firestore** (NoSQL document model) and **Firebase Storage** (private bucket mediated by backend authorization).

---

## Key Business Rules Preserved

- Seller verification is separate from property verification.
- Inspectors submit field findings; Administrators make final property decisions.
- Approved listings are not automatically published; publication requires all eligibility checks (active user, approved seller, approved property verification, passed inspection when required, and active/grace-period subscription listing capacity).
- Subscription plans: `Starter Free` (0 ETB, 1 listing), `Growth Monthly` (1,500 ETB, 10 listings), `Agency Annual` (15,000 ETB, 50 listings) with a 7-day post-expiry grace period and no auto-renewal.
- Payments are manually verified via uploaded bank transfer or Telebirr receipts; rejected payment retries create new payment records.
- Buyers browse and contact sellers free of charge; zero sales commission.

---

## Local Development

### 1. Backend
```powershell
cd backend
# Configure .env with FIREBASE_PROJECT_ID, FIREBASE_STORAGE_BUCKET, FIREBASE_SERVICE_ACCOUNT_PATH
mvn spring-boot:run
```

### 2. Frontend
```powershell
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173` (Vite proxies `/api` to `http://localhost:8080`).

---

## Documentation Index

- [MIGRATION_AUDIT.md](MIGRATION_AUDIT.md) — Pre-migration repository audit
- [MIGRATION_PLAN.md](MIGRATION_PLAN.md) — Staged migration plan
- [FIRESTORE_DATABASE_DESIGN.md](FIRESTORE_DATABASE_DESIGN.md) — Firestore collections, uniqueness guards, and indexes
- [API_DESIGN.md](API_DESIGN.md) — REST API specification (`/api/v1/**`)
- [TECH_STACK.md](TECH_STACK.md) — Technology stack overview
- [TESTING_PLAN.md](TESTING_PLAN.md) — Verification and QA plan
- [DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md) — Cloud Run & Firebase Hosting deployment guide
