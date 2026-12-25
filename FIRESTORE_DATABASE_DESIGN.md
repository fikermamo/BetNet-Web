# Bet Net — Cloud Firestore Database Design

This document defines the document-oriented **Firebase Cloud Firestore** schema designed for the Bet Net Real Estate Marketplace domain model, replacing the MySQL relational schema (`V1`–`V10`).

---

## 1. Design Principles

1. **Preserve Entity Identifiers**: Every entity keeps its existing UUID string as its Firestore document ID (`docId = entity.id().toString()`), preserving all cross-document references and API contracts.
2. **Atomic Uniqueness Guards**: Firestore has no native `UNIQUE` column constraint. Uniqueness is enforced via Firestore **transactions** (`Firestore.runTransaction`) with deterministic guard documents:
   - `unique_emails/{sha256(emailLower)}` → `{ userId }`
   - `unique_phones/{normalizedPhone}` → `{ userId }`
   - `unique_bank_tx/{upperBankTransactionId}` → `{ paymentId }`
   - `unique_payment_events/{providerEventId}` → `{ eventId }`
3. **Role & Permission Mapping**: `roles` (`BUYER`, `SELLER`, `ADMIN`, `INSPECTOR`) and `admin_permissions` (`PERM_MANAGE_USERS`, `PERM_REVIEW_SELLER`, `PERM_REVIEW_PROPERTY`, `PERM_MANAGE_SUBSCRIPTIONS`, `PERM_MODERATE_CONTENT`, `PERM_VIEW_AUDIT_LOGS`) are stored directly as string arrays (`roles`, `permissions`) on `users/{userId}` (or derived from `RoleName` → `AdminPermissionCode` mapping), eliminating `user_roles` / `role_permissions` join tables.
4. **Composite & Idempotent Document Keys**:
   - `favorites/{buyerId}_{propertyId}` ensures idempotent `insertIfAbsent` and O(1) `exists(buyerId, propertyId)` without scanning.
5. **Exact Decimal & Timestamp Fidelity**:
   - Monetary amounts (`price`, `amount`, `submittedAmount`, `areaSize`, `latitude`, `longitude`) are stored as normalized decimal strings (exact `BigDecimal` precision) alongside numeric `priceNum` / `areaSizeNum` fields where range queries are needed.
   - `Instant` fields are stored as Firestore `Timestamp`s.
6. **Historical & Audit Immutability**:
   - `audit_logs`, `seller_verification_history`, `property_verifications`, `payments`, and `payment_events` are append-only historical records. Rejected payment retries create new `payments` documents.

---

## 2. Collections & Document Structures

| Collection | Document ID | Key Fields | Notes / Indexes |
| :--- | :--- | :--- | :--- |
| `users` | `userId` (UUID) | `fullName`, `email`, `emailLower`, `phone`, `passwordHash`, `accountStatus`, `roles[]`, `permissions[]`, `emailVerifiedAt`, `phoneVerifiedAt`, `createdAt`, `updatedAt` | Query by `emailLower`, `phone`, `accountStatus`, `roles` (`array-contains`) |
| `email_verification_tokens` | `tokenId` (UUID) | `userId`, `tokenHash`, `expiresAt`, `usedAt`, `createdAt`, `attemptCount`, `maxAttempts` | Query by `tokenHash`, `userId` |
| `password_reset_tokens` | `tokenId` (UUID) | `userId`, `tokenHash`, `expiresAt`, `usedAt`, `createdAt` | Query by `tokenHash`, `userId` |
| `audit_logs` | `logId` (UUID) | `actorId`, `action`, `entityType`, `entityId`, `metadataJson`, `createdAt` | Ordered by `createdAt DESC` |
| `seller_profiles` | `sellerId` (UUID) | `userId`, `sellerType`, `displayName`, `bio`, `businessRegistrationNumber`, `licenseNumber`, `verificationStatus`, `reviewNotes`, `reviewedBy`, `reviewedAt`, `createdAt`, `updatedAt` | Query by `userId`, `verificationStatus`, `sellerType` |
| `seller_verification_documents` | `docId` (UUID) | `sellerId`, `documentType`, `originalFilename`, `contentType`, `fileSizeBytes`, `privateFileKey`, `reviewStatus`, `reviewerId`, `rejectionReason`, `submittedAt`, `reviewedAt`, `createdAt` | Query by `sellerId` ordered by `submittedAt DESC` |
| `seller_verification_history` | `historyId` (UUID) | `sellerId`, `previousStatus`, `newStatus`, `actorId`, `actorName`, `notes`, `createdAt` | Query by `sellerId` ordered by `createdAt DESC` |
| `properties` | `propertyId` (UUID) | `sellerId`, `title`, `description`, `propertyType`, `listingType`, `price` (string), `priceNum` (double), `currency`, `bedrooms`, `bathrooms`, `areaSize` (string), `areaSizeNum` (double), `areaUnit`, `landSize`, `buildingSize`, `country`, `region`, `city`, `cityLower`, `subCity`, `neighborhood`, `addressDetails`, `latitude`, `longitude`, `videoUrl`, `listingStatus`, `createdAt`, `updatedAt` | Public visibility enforces `listingStatus == PUBLISHED`, active owner, approved seller, approved latest property verification, and passed inspection when required |
| `property_images` | `imageId` (UUID) | `propertyId`, `originalFilename`, `contentType`, `fileSizeBytes`, `storageKey`, `displayOrder`, `primary`, `createdAt` | Query by `propertyId` |
| `property_documents` | `docId` (UUID) | `propertyId`, `documentType`, `originalFilename`, `contentType`, `fileSizeBytes`, `privateFileKey`, `submittedAt`, `createdAt` | Query by `propertyId` |
| `property_verifications` | `verificationId` (UUID) | `propertyId`, `verificationStatus`, `reviewerId`, `reviewNotes`, `inspectionRequired`, `approvedAt`, `createdAt`, `updatedAt` | Query by `propertyId` ordered by `updatedAt DESC, createdAt DESC` |
| `property_inspections` | `inspectionId` (UUID) | `propertyId`, `inspectorId`, `scheduledAt`, `inspectionDate`, `inspectionResult`, `findings`, `evidenceFileKeysJson`, `createdAt`, `updatedAt` | Query by `propertyId`, `inspectorId`, `inspectionResult` |
| `favorites` | `{buyerId}_{propertyId}` | `id`, `buyerId`, `propertyId`, `createdAt` | Query by `buyerId` ordered by `createdAt DESC` |
| `subscription_plans` | `planId` (UUID) | `name`, `description`, `price` (string), `priceNum` (double), `currency`, `billingInterval`, `maxActiveListings`, `featuresJson`, `active`, `createdAt`, `updatedAt` | Seeded with `Starter Free`, `Growth Monthly`, `Agency Annual` |
| `subscriptions` | `subscriptionId` (UUID) | `sellerId`, `planId`, `subscriptionStatus`, `startDate`, `endDate`, `gracePeriodEnd`, `autoRenew`, `createdAt`, `updatedAt` | Query by `sellerId`, `subscriptionStatus` |
| `payments` | `paymentId` (UUID) | `sellerId`, `subscriptionId`, `amount` (string), `amountNum` (double), `currency`, `paymentProvider`, `transactionReference`, `providerTransactionId`, `paymentStatus`, `payerName`, `submittedAmount` (string), `paymentDate`, `bankTransactionId`, `bankTransactionIdUpper`, `receiptStorageKey`, `receiptFileName`, `receiptContentType`, `receiptSizeBytes`, `submittedAt`, `verifiedBy`, `verifiedAt`, `rejectionReason`, `paidAt`, `createdAt`, `updatedAt` | Atomic status transitions (`PENDING` → `PENDING_VERIFICATION` → `SUCCESS`/`REJECTED`) via Firestore transactions |
| `payment_events` | `eventId` (UUID) | `paymentId`, `providerEventId`, `eventType`, `eventPayloadJson`, `processedAt`, `createdAt` | Query by `paymentId` |
| `bank_account_configs` | `configId` (UUID) | `bankName`, `accountHolderName`, `accountNumber`, `telebirrNumber`, `instructions`, `active`, `updatedBy`, `createdAt`, `updatedAt` | Active manual bank/Telebirr payment instructions |
| `inquiries` | `inquiryId` (UUID) | `buyerId`, `sellerId`, `propertyId`, `subject`, `inquiryStatus`, `createdAt`, `updatedAt` | Query by `buyerId`, `sellerId`, `propertyId` |
| `conversations` | `conversationId` (UUID) | `inquiryId`, `createdAt` | 1:1 with `inquiries` |
| `messages` | `messageId` (UUID) | `conversationId`, `senderId`, `messageContent`, `sentAt`, `readAt` | Query by `conversationId` ordered by `sentAt ASC` |
| `appointments` | `appointmentId` (UUID) | `inquiryId`, `requestedStartAt`, `requestedEndAt`, `appointmentStatus`, `meetingLocation`, `sellerResponse`, `cancelledByUserId`, `createdAt`, `updatedAt` | Query by `inquiryId`, `appointmentStatus` |
| `notifications` | `notificationId` (UUID) | `userId`, `notificationType`, `title`, `message`, `payloadJson`, `read`, `createdAt`, `readAt` | Query by `userId`, `read` |
| `reports` | `reportId` (UUID) | `reporterId`, `propertyId`, `reportedUserId`, `reason`, `description`, `reportStatus`, `resolution`, `reviewerId`, `createdAt`, `updatedAt` | Query by `reportStatus` |
| `land_admin_offices` | `officeId` (UUID) | `officeName`, `region`, `city`, `subCity`, `department`, `officialEmail`, `emailVerified`, `acceptsEmail`, `phone`, `physicalAddress`, `notes`, `active`, `verifiedBy`, `verifiedAt`, `createdAt`, `updatedAt` | Verified Ethiopian Land Administration Offices |
| `land_admin_communications` | `commId` (UUID) | `propertyVerificationId`, `propertyId`, `officeId`, `channel`, `direction`, `threadId`, `messageIdHeader`, `inReplyToHeader`, `subject`, `body`, `recipientEmail`, `senderEmail`, `status`, `failureReason`, `officialName`, `department`, `referenceNumber`, `contactedAt`, `adminId`, `adminConfirmed`, `attachments[]`, `createdAt`, `updatedAt` | Query by `propertyVerificationId`, `threadId`, `messageIdHeader` |

---

## 3. Security Model

- **Firestore Security Rules (`firestore.rules`)**: All direct client reads/writes are denied (`allow read, write: if false;`) because all data access is mediated by the Spring Boot backend using the Firebase Admin SDK with server-side RBAC, ownership checks, and validation.
- **Firebase Storage Rules (`storage.rules`)**: All direct client reads/writes are denied (`allow read, write: if false;`). Property images and private verification/receipt files are validated and served exclusively through authorized Spring Boot endpoints.
