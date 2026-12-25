# BetNet — Phase 1 Transaction & Commission Implementation Audit

## 1. Executive Summary

This audit inspects the existing BetNet codebase (`backend/` Java 25 Spring Boot + Firestore/Firebase Storage + `inmemory` local mode, and `frontend/` React + Vite) to identify what transaction, inquiry, publishing, payment, notification, and administrative capabilities already exist, what can be reused directly, and what must be built or extended for the **2% Buyer + 2% Seller (4% Total) Commission, Versioned Digital Agreement, Transaction Lifecycle, Handover, and Dispute System**.

No destructive changes were made during this audit.

---

## 2. Existing Features & Reusable Components

### 2.1 Inquiry, Messaging, and Viewing Appointments
- **Backend**:
  - [InquiryService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/engagement/InquiryService.java): Handles `createInquiry`, `sendMessage`, conversation creation, and notifications (`NotificationService.notifySafely`), enforcing that sellers cannot inquire on their own published properties.
  - [AppointmentService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/engagement/AppointmentService.java): Handles viewing appointment creation, seller acceptance/rejection/rescheduling, cancellation, and completion.
  - [InquiryAndConversationApiController.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/presentation/api/InquiryAndConversationApiController.java) & [AppointmentApiController.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/presentation/api/AppointmentApiController.java).
- **Frontend**:
  - [PropertyDetailPage.jsx](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/frontend/src/pages/PropertyDetailPage.jsx): Inquiry form with **Contact BetNet**, **Show phone**, and **Book a tour** toggle.
  - [AccountPages.jsx](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/frontend/src/pages/AccountPages.jsx): `InquiriesPage`, `MessagesPage`, `AppointmentsPage`.
- **Gap for Phase 2–3**:
  - No digital commission agreement acceptance check currently gates `InquiryService.createInquiry` or `PropertyDetailPage` contact submission.

### 2.2 Property Publishing, Verification & File Storage
- **Backend**:
  - [PropertyService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/property/PropertyService.java): `createDraft`, `updateProperty`, `submitForReview`, `changeListingStatusBySeller` (with `assertPublishEligible` checking seller verification, property verification, and subscription limits), plus `ListingStatus.SOLD`.
  - [PropertyVerificationService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/property/PropertyVerificationService.java) & [InspectionService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/property/InspectionService.java).
  - [FirebaseStorageService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/seller/FirebaseStorageService.java), [PrivateFileStorageService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/seller/PrivateFileStorageService.java), and [FileUploadValidator.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/seller/FileUploadValidator.java) (10 MB cap, PDF/PNG/JPEG/WebP magic-byte inspection).
- **Gap for Phase 2–3**:
  - `changeListingStatusBySeller(..., PUBLISHED)` does not yet require Seller Commission Agreement acceptance for the current active agreement version.

### 2.3 Existing Sale Transaction, Subscription & Payment Infrastructure
- **Subscription Payments** (separate from sale commissions — **must remain separate**):
  - [SubscriptionService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/subscription/SubscriptionService.java), [PaymentService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/payment/PaymentService.java), [BankAccountConfigRepository.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/repository/payment/BankAccountConfigRepository.java) (admin-managed bank/Telebirr instructions!).
- **Early Sale Transaction Module**:
  - [PurchaseRequest.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/domain/entity/PurchaseRequest.java), [SaleTransaction.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/domain/entity/SaleTransaction.java), [TransactionEvent.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/domain/entity/TransactionEvent.java).
  - [SaleTransactionService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/sale/SaleTransactionService.java) & [SaleTransactionApiController.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/presentation/api/SaleTransactionApiController.java).
- **Gaps in Existing Sale Module**:
  - Currently computes only a single seller-side `commissionRate` (`0.02`) rather than **separate `buyerCommissionRate` (`0.02`), `sellerCommissionRate` (`0.02`), `buyerCommissionAmount`, `sellerCommissionAmount`, and 4% total BetNet commission**.
  - Lacks versioned `Agreement` & immutable `AgreementAcceptance` records (capturing accepted rates & version per party).
  - Lacks multi-step `PriceProposal` negotiation & dual-party price confirmation history (`transactionPriceHistory`).
  - Lacks `TransactionDocument` (private written sale agreements stored via `FileStorageService`).
  - Lacks separate `PropertyPayment` tracking (buyer-reported payment to seller + seller receipt confirmation) vs `CommissionPayment` (buyer/seller receipt uploads + admin verification/rejection with resubmission history).
  - Lacks `HandoverConfirmation` (buyer + seller confirmations before admin completion).
  - Lacks `TransactionDispute` / cancellation workflow tied to transactions.

### 2.4 Notifications, Moderation, Audit & Land Administration
- **Reusable Infrastructure**:
  - [NotificationService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/engagement/NotificationService.java): Safe `REQUIRES_NEW` notification insertion (`notifySafely`).
  - [AuditService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/administration/AuditService.java): Platform-wide audit logging.
  - [ReportService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/moderation/ReportService.java): User & property reporting.
  - [LandAdminCommunicationService.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/service/landadmin/LandAdminCommunicationService.java): Admin-managed external verification with Ethiopian Land Administration Offices.
- **Security**:
  - [SecurityConfig.java](file:///c:/Users/HELLO/Downloads/Bet_Net-main/Bet_Net-main/backend/src/main/java/com/realestate/security/SecurityConfig.java): Session + CSRF (`CookieCsrfTokenRepository`), BCrypt (strength 12), `@EnableMethodSecurity` (`@PreAuthorize`), strict CSP and CORS.

---

## 3. Recommended Phased Extension Plan

1. **Phase 2 — Agreement & Commission Foundation**:
   - Add `CommissionAgreement` (versioned, immutable once published, admin-managed) and `AgreementAcceptance` (immutable server-timestamped records).
   - Configure default `2%` buyer rate and `2%` seller rate (`4%` total), preserved per transaction at acceptance time.
   - Add frontend **Agreement Modal** (`View Full Agreement`, `Decline`, `I Agree & Continue`) and **Full Agreement Viewer** (`/agreements/:type`) with draft Ethiopian legal review notice.
2. **Phase 3 — Buyer & Seller Acceptance Enforcement**:
   - Gate `InquiryService.createInquiry` (and message sending) on Buyer Commission Agreement acceptance; gate `PropertyService.changeListingStatusBySeller(..., PUBLISHED)` on Seller Commission Agreement acceptance.
   - Ensure declining cancels the action cleanly without mutating user accounts or property status.
3. **Phase 4–6 — Complete Transaction Lifecycle, Payments & Handover**:
   - Extend `SaleTransaction` statuses (`INITIATED`, `NEGOTIATING`, `PRICE_AGREED`, `AGREEMENT_CONFIRMED`, `SALE_AGREEMENT_SUBMITTED`, `PAYMENT_PENDING`, `COMMISSION_PENDING`, `HANDOVER_PENDING`, `UNDER_ADMIN_REVIEW`, `COMPLETED`, `CANCELLED`, `DISPUTED`, `REJECTED`).
   - Add `PriceProposal` history, `TransactionDocument` uploads, separate `PropertyPayment` & `CommissionPayment` workflows, `HandoverConfirmation`, and Admin completion (setting `ListingStatus.SOLD` and disabling new inquiries/offers).
4. **Phase 7–8 — Disputes, Land Verification Link, Dashboards & Notifications**:
   - Add transaction `Dispute` / cancellation handling, link `LandAdminCommunication` status into transaction review, and update Buyer, Seller, and Admin dashboards with real backend data and progress timelines.
5. **Phase 9–10 — Automated Tests & Documentation**:
   - Add comprehensive unit, security, and state-transition tests (`mvn test`), verify frontend build (`vite build`), and update `FIRESTORE_DATABASE_DESIGN.md`, `API_DESIGN.md`, `COMMISSION_POLICY.md`, and `TRANSACTION_WORKFLOW.md`.
