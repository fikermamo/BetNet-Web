# Bet Net — Testing & Quality Assurance Plan

## 1. Automated Backend Tests (`mvn test`)
Run from `backend/`:
- **Auth & Account Security** (`AuthServiceTest`): Registration, email verification tokens, login, password reset, rate limiting.
- **Users & Roles** (`UserRoleManagementTest`): Role assignment/revocation, status updates, permission checks.
- **Seller Verification & Storage** (`SellerServiceAndStorageTest`, `FirebaseStorageAndSupportTest`): Required documents by seller type, upload validation (10 MB, PDF/PNG/JPEG magic headers), path-traversal rejection, `FirestoreSupport` marshalling.
- **Properties & Eligibility** (`PropertyServiceAndEligibilityTest`, `PropertySearchMatcherTest`, `PropertyVerificationAndInspectionTest`, `FavoriteServiceTest`): Public eligibility rules, typo-tolerant search, inspection findings vs admin decisions.
- **Subscriptions & Payments** (`SubscriptionAndPaymentServiceTest`): Plan limits, 7-day grace period, manual bank/Telebirr payment submission, verification, rejection, and retry creating new records.
- **Engagement & Moderation** (`InquiryAppointmentModerationTest`): Inquiries, messaging, viewing appointments, notifications, reports.
- **REST API Security & RBAC** (`SecurityAndControllerWebTest`, `PropertyAndMarketplaceWebTest`, `Phase3EngagementAndAdminWebTest`): Unauthenticated `401`, permission-denied `403`, CSRF protection, and authorized `200`/`201` responses.

## 2. Frontend Build Verification (`npm run build`)
Run from `frontend/`:
- Verify zero Vite/Rollup bundling errors and confirm `frontend/dist/` output.

## 3. End-to-End Manual / Staging QA Checklist
1. **Registration & Email Verification**: Register Buyer/Seller -> verify 6-digit token -> sign in.
2. **Seller Onboarding & Verification**: Create seller profile -> upload ID/license -> submit -> Admin approves.
3. **Property Lifecycle**: Seller creates draft -> uploads images & deed -> submits -> Inspector submits findings (if required) -> Admin approves -> Seller publishes -> visible on public `/properties`.
4. **Subscription & Manual Payment**: Seller selects `Growth Monthly` -> submits bank/Telebirr receipt -> Admin verifies -> listing limit increases to 10.
5. **Inquiries & Appointments**: Buyer sends inquiry + viewing request -> Seller responds & messages in real time.
