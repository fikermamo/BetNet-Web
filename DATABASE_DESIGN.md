# DATABASE DESIGN — REAL ESTATE MARKETPLACE

**Document:** `DATABASE_DESIGN.md`  
**Version:** 1.0  
**Status:** Initial database design  
**Database:** MySQL Community Server  
**Backend:** Java 25 + Spring Boot  
**Data Access:** JDBC / Spring JdbcTemplate  
**Architecture:** Modified Layered and Clean Architecture

---

# 1. Purpose

This document defines the initial database structure for the Real Estate Marketplace Management System.

The database must support:

- The JavaFX desktop application.
- The web application.
- The shared Spring Boot backend.
- User accounts and multiple user roles.
- Seller registration and verification.
- Property listings and property verification.
- Subscription plans and payments.
- Property images and supporting documents.
- Favorites, inquiries, messaging, and appointments.
- Notifications, reports, and administrative audit logs.

The database must support the complete system described in `PROJECT_REQUIREMENTS.md` and `SYSTEM_DESIGN_AND_WORKFLOWS.md`.

This is a logical design. The implementation team must convert it into version-controlled SQL migration files.

# 2. Database Design Principles

The following principles must be followed.

1. Use MySQL as the primary relational database.
2. Use InnoDB as the storage engine.
3. Use `utf8mb4` character encoding.
4. Use foreign keys to maintain referential integrity.
5. Use primary keys for all tables.
6. Use appropriate unique constraints to prevent duplicate records.
7. Use indexes for frequently searched and filtered data.
8. Use database transactions for operations that involve multiple related changes.
9. Store monetary values using `DECIMAL`, never floating-point types.
10. Store timestamps consistently in UTC.
11. Never store plain-text passwords.
12. Never store private document URLs as publicly accessible links.
13. Preserve important historical records.
14. Avoid unnecessary duplication of data.
15. Keep database access inside the backend's Data Access layer.

## 2.1 Primary Key Strategy

Use UUID-based identifiers for database records.

Recommended initial representation:

`CHAR(36)`

Example:

`550e8400-e29b-41d4-a716-446655440000`

UUIDs make identifiers harder to guess than sequential public identifiers and allow records to be created without relying on auto-increment values.

The Java backend must generate and validate UUIDs consistently.

## 2.2 Common Audit Fields

Where appropriate, tables should contain:

- `id` — primary key.
- `created_at` — record creation timestamp.
- `updated_at` — last modification timestamp.

Use:

- `DATETIME(6)` for timestamps.
- UTC for stored timestamps.
- Java `Instant` or an equivalent UTC-aware representation in the backend.

Not every table needs both timestamps. Append-only history and event tables may only need `created_at`.

# 3. Database Modules

Organize the database logically around these modules.

| Module | Main responsibility |
|---|---|
| Accounts | Users, roles, and seller profiles |
| Seller Verification | Seller identity and authorization evidence |
| Subscription | Plans, subscriptions, and eligibility |
| Payments | Payment records and provider events |
| Properties | Property information, images, and documents |
| Property Verification | Property review and inspections |
| Favorites | Saved properties |
| Inquiries | Buyer-to-seller inquiries |
| Messaging | Conversations and messages |
| Appointments | Property viewing requests |
| Notifications | User notifications |
| Administration | Reports, permissions, and audit logs |

These are logical modules. They do not need separate databases.

# 4. Proposed Database Tables

## 4.1 Accounts and User Management

### Table: `users`

Stores the main account information.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| full_name | VARCHAR(150) | User's full name |
| email | VARCHAR(255) | Email address, nullable if phone-only registration is supported |
| phone | VARCHAR(30) | Phone number, nullable if email-only registration is supported |
| password_hash | VARCHAR(255) | Secure password hash |
| account_status | VARCHAR(30) | Account status |
| email_verified_at | DATETIME(6) | Email verification time |
| phone_verified_at | DATETIME(6) | Phone verification time |
| created_at | DATETIME(6) | Creation time |
| updated_at | DATETIME(6) | Last update time |

Rules:

- Email must be unique when provided.
- Phone must be unique when provided.
- At least one supported login identifier must be present.
- Passwords must be securely hashed.
- Suspended or inactive accounts must not access protected features.
- Do not store passwords in plain text.

Possible account statuses:

- `ACTIVE`
- `PENDING_VERIFICATION`
- `SUSPENDED`
- `DEACTIVATED`

### Table: `roles`

Stores the system roles.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| role_name | VARCHAR(50) | Unique role name |
| description | VARCHAR(255) | Role description |

Initial roles:

- `BUYER`
- `SELLER`
- `ADMIN`
- `INSPECTOR`

An account may have multiple roles. For example, one user can be both a buyer and a seller.

### Table: `user_roles`

Connects users with their roles.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| user_id | CHAR(36) | Foreign key to users |
| role_id | CHAR(36) | Foreign key to roles |
| assigned_at | DATETIME(6) | Assignment time |

Constraints:

- Foreign key to `users.id`.
- Foreign key to `roles.id`.
- Unique combination of `user_id` and `role_id`.

### Table: `admin_permissions`

Stores individual administrative permissions.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| permission_code | VARCHAR(100) | Unique permission identifier |
| description | VARCHAR(255) | Permission description |

Examples:

- `REVIEW_SELLER`
- `REVIEW_PROPERTY`
- `MANAGE_PAYMENTS`
- `MANAGE_USERS`
- `MANAGE_REPORTS`
- `VIEW_AUDIT_LOGS`

### Table: `role_permissions`

Connects administrative roles with their permissions.

| Column | Suggested Type | Description |
|---|---|---|
| role_id | CHAR(36) | Foreign key to roles |
| permission_id | CHAR(36) | Foreign key to admin_permissions |

Use a composite primary key consisting of `role_id` and `permission_id`.

The backend must enforce permissions. Hiding a button in the frontend is not sufficient security.

### Table: `email_verification_tokens`

Stores single-use hashed tokens for email verification during registration.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| user_id | CHAR(36) | Foreign key to users |
| token_hash | CHAR(64) | Unique SHA-256 token hash |
| expires_at | DATETIME(6) | Token expiration time |
| used_at | DATETIME(6) | Nullable verification timestamp |
| created_at | DATETIME(6) | Creation time |

## 4.2 Seller Management and Verification

### Table: `seller_profiles`

Stores seller-specific information.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| user_id | CHAR(36) | Unique foreign key to users |
| seller_type | VARCHAR(40) | Seller category |
| verification_status | VARCHAR(30) | Verification status |
| created_at | DATETIME(6) | Creation time |
| updated_at | DATETIME(6) | Last update time |

Seller types:

- `OWNER`
- `AUTHORIZED_REPRESENTATIVE`
- `AGENT`
- `COMPANY`

Verification statuses:

- `NOT_SUBMITTED`
- `PENDING`
- `UNDER_REVIEW`
- `APPROVED`
- `REJECTED`
- `REQUIRES_MORE_INFORMATION`

A user can have only one seller profile.

### Table: `seller_verification_history`

Stores chronological seller verification submissions and administrator review decisions.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| seller_id | CHAR(36) | Foreign key to seller_profiles |
| previous_status | VARCHAR(30) | Previous verification status |
| new_status | VARCHAR(30) | New verification status |
| actor_id | CHAR(36) | Nullable foreign key to users |
| notes | TEXT | Submission or reviewer feedback notes |
| created_at | DATETIME(6) | Event timestamp |

### Table: `seller_verification_documents`

Stores private seller identity and authorization evidence metadata.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| seller_id | CHAR(36) | Foreign key to seller_profiles |
| document_type | VARCHAR(60) | Type of document |
| private_file_key | VARCHAR(500) | Private storage identifier |
| review_status | VARCHAR(30) | Review status |
| reviewer_id | CHAR(36) | Nullable foreign key to users |
| rejection_reason | TEXT | Reason for rejection |
| submitted_at | DATETIME(6) | Submission time |
| reviewed_at | DATETIME(6) | Review time |
| created_at | DATETIME(6) | Creation time |

Important:

- Store the file's storage key, not a public file URL.
- Only authorized users may access the document.
- Record who reviewed the evidence.
- Do not expose identity documents through public property pages.

## 4.3 Subscription Management

### Table: `subscription_plans`

Stores the available seller subscription plans.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| name | VARCHAR(100) | Plan name |
| description | TEXT | Plan description |
| price | DECIMAL(12,2) | Plan price |
| currency | CHAR(3) | Currency code |
| billing_interval | VARCHAR(30) | Billing interval |
| max_active_listings | INT | Maximum active published listings |
| features | JSON | Configurable plan features |
| is_active | BOOLEAN | Whether the plan is available |
| created_at | DATETIME(6) | Creation time |
| updated_at | DATETIME(6) | Last update time |

Initial plan concept:

- Free plan: one active published listing.
- Paid plans: configurable listing limits and additional features.

Do not invent final subscription prices, currency, or billing intervals. These are pending product-owner decisions.

### Table: `subscriptions`

Stores seller subscription records, including historical subscriptions.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| seller_id | CHAR(36) | Foreign key to seller_profiles |
| plan_id | CHAR(36) | Foreign key to subscription_plans |
| subscription_status | VARCHAR(30) | Subscription status |
| start_date | DATETIME(6) | Start time |
| end_date | DATETIME(6) | Expiration time |
| grace_period_end | DATETIME(6) | End of grace period |
| auto_renew | BOOLEAN | Renewal preference, if supported |
| created_at | DATETIME(6) | Creation time |
| updated_at | DATETIME(6) | Last update time |

Possible statuses:

- `PENDING`
- `ACTIVE`
- `GRACE_PERIOD`
- `EXPIRED`
- `CANCELLED`
- `SUSPENDED`

Business rules:

- A seller can have historical subscription records.
- A seller may pay while verification is pending.
- An active subscription does not automatically approve seller verification.
- Subscription expiry has a seven-day grace period.
- Existing eligible listings may remain visible during the grace period.
- New publishing and applicable premium benefits must be blocked during grace.
- After grace, paid-plan listings must be hidden while their records are retained.
- Renewal must trigger an eligibility check before listings become visible again.

The backend must enforce subscription eligibility and listing limits transactionally.

## 4.4 Payment Management

### Table: `payments`

Stores payment attempts and verified payment results.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| seller_id | CHAR(36) | Foreign key to seller_profiles |
| subscription_id | CHAR(36) | Nullable foreign key to subscriptions |
| amount | DECIMAL(12,2) | Payment amount |
| currency | CHAR(3) | Currency code |
| payment_provider | VARCHAR(60) | Payment provider |
| transaction_reference | VARCHAR(150) | Unique internal transaction reference |
| provider_transaction_id | VARCHAR(150) | Provider transaction ID, unique when available |
| payment_status | VARCHAR(30) | Payment status |
| paid_at | DATETIME(6) | Confirmed payment time |
| created_at | DATETIME(6) | Creation time |

Possible statuses:

- `PENDING`
- `PROCESSING`
- `SUCCESS`
- `FAILED`
- `CANCELLED`
- `REFUNDED`

Rules:

- A payment must not be marked successful based only on a frontend response.
- The backend must verify payment through the trusted provider process.
- Transaction references must be unique.
- Store the actual confirmed amount and currency.
- Payment processing must be idempotent.
- A payment record must remain available for financial history.

### Table: `payment_events`

Stores payment-provider callback or webhook events.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| payment_id | CHAR(36) | Foreign key to payments |
| provider_event_id | VARCHAR(150) | Unique where supported by provider |
| event_type | VARCHAR(100) | Event type |
| event_payload | JSON | Restricted event data |
| processed_at | DATETIME(6) | Processing time |
| created_at | DATETIME(6) | Event receipt time |

Security requirements:

- Validate provider signatures or other supported verification mechanisms.
- Prevent duplicate event processing.
- Do not store passwords, secret keys, or unnecessary personal data in event payloads.
- Restrict access to payment event records.

## 4.5 Property Management

### Table: `properties`

Stores property information and listing data.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| seller_id | CHAR(36) | Foreign key to seller_profiles |
| title | VARCHAR(200) | Property title |
| description | TEXT | Full description |
| property_type | VARCHAR(50) | Property category |
| listing_type | VARCHAR(30) | Sale or rent |
| price | DECIMAL(15,2) | Property price |
| currency | CHAR(3) | Currency code |
| bedrooms | INT | Number of bedrooms |
| bathrooms | INT | Number of bathrooms |
| area_size | DECIMAL(12,2) | Property size |
| area_unit | VARCHAR(20) | Size unit |
| country | VARCHAR(100) | Country |
| region | VARCHAR(100) | Region or state |
| city | VARCHAR(100) | City |
| sub_city | VARCHAR(100) | Sub-city or district |
| neighborhood | VARCHAR(150) | Neighborhood |
| address_details | VARCHAR(255) | Additional address details |
| latitude | DECIMAL(10,7) | Optional latitude |
| longitude | DECIMAL(10,7) | Optional longitude |
| listing_status | VARCHAR(30) | Listing status |
| created_at | DATETIME(6) | Creation time |
| updated_at | DATETIME(6) | Last update time |

Possible property types:

- `HOUSE`
- `APARTMENT`
- `LAND`
- `COMMERCIAL`
- `OFFICE`
- `OTHER`

Possible listing types:

- `FOR_SALE`
- `FOR_RENT`

Possible listing statuses:

- `DRAFT`
- `PENDING_REVIEW`
- `REQUIRES_CORRECTION`
- `APPROVED`
- `PUBLISHED`
- `REJECTED`
- `SOLD`
- `UNAVAILABLE`
- `SUSPENDED`
- `HIDDEN`

Important rules:

- A property belongs to one seller profile.
- A seller can own multiple property records.
- Only eligible published listings may appear in public search.
- Property visibility depends on seller verification, property verification, subscription eligibility, and listing capacity.
- Do not treat `listing_status = PUBLISHED` as the only condition for public visibility. The backend must evaluate all publication conditions.

### Table: `property_images`

Stores property image metadata.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| property_id | CHAR(36) | Foreign key to properties |
| storage_key | VARCHAR(500) | Image storage identifier |
| display_order | INT | Image order |
| is_primary | BOOLEAN | Main property image |
| created_at | DATETIME(6) | Upload time |

Rules:

- One property can have multiple images.
- Images must be validated before storage.
- Sellers must be able to reorder images.
- Each property should have at most one primary image.
- Public image delivery must be controlled.
- Do not store image binary data directly in the database unless specifically justified.

### Table: `property_documents`

Stores private supporting property documents.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| property_id | CHAR(36) | Foreign key to properties |
| document_type | VARCHAR(60) | Document category |
| private_file_key | VARCHAR(500) | Private storage identifier |
| submitted_at | DATETIME(6) | Submission time |
| created_at | DATETIME(6) | Creation time |

Property documents must not be accessible through public listing pages.

## 4.6 Property Verification and Inspection

### Table: `property_verifications`

Stores property review records.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| property_id | CHAR(36) | Foreign key to properties |
| verification_status | VARCHAR(30) | Review status |
| reviewer_id | CHAR(36) | Nullable foreign key to users |
| review_notes | TEXT | Review notes |
| inspection_required | BOOLEAN | Whether physical inspection is required |
| approved_at | DATETIME(6) | Approval time |
| created_at | DATETIME(6) | Creation time |
| updated_at | DATETIME(6) | Last update time |

Possible statuses:

- `PENDING`
- `UNDER_REVIEW`
- `APPROVED`
- `REJECTED`
- `REQUIRES_MORE_INFORMATION`

A property can have multiple verification records over time. Preserve the history of important review decisions.

### Table: `property_inspections`

Stores physical inspection assignments and reports.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| property_id | CHAR(36) | Foreign key to properties |
| inspector_id | CHAR(36) | Foreign key to users |
| scheduled_at | DATETIME(6) | Scheduled time |
| inspection_date | DATETIME(6) | Actual visit time |
| inspection_result | VARCHAR(30) | Inspection outcome |
| findings | TEXT | Inspector findings |
| evidence_file_keys | JSON | Private evidence storage keys |
| created_at | DATETIME(6) | Creation time |

Possible outcomes:

- `PENDING`
- `SCHEDULED`
- `COMPLETED`
- `PASSED`
- `FAILED`
- `CANCELLED`

An inspector submits findings. The authorized administrator makes the platform's final property-verification decision.

## 4.7 Favorites

### Table: `favorites`

Stores properties saved by buyers.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| buyer_id | CHAR(36) | Foreign key to users |
| property_id | CHAR(36) | Foreign key to properties |
| created_at | DATETIME(6) | Save time |

Constraints:

- A buyer cannot favorite the same property more than once.
- Add a unique constraint on `(buyer_id, property_id)`.
- Buyers can remove their favorites.

## 4.8 Inquiries and Messaging

### Table: `inquiries`

Stores buyer interest in a property.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| buyer_id | CHAR(36) | Foreign key to users |
| seller_id | CHAR(36) | Foreign key to seller_profiles |
| property_id | CHAR(36) | Foreign key to properties |
| inquiry_status | VARCHAR(30) | Inquiry status |
| created_at | DATETIME(6) | Creation time |
| updated_at | DATETIME(6) | Last update time |

Possible statuses:

- `NEW`
- `OPEN`
- `IN_DISCUSSION`
- `VIEWING_REQUESTED`
- `CLOSED`
- `CANCELLED`

An inquiry must reference one buyer, one seller, and one property.

### Table: `conversations`

Stores conversations connected to inquiries.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| inquiry_id | CHAR(36) | Unique foreign key to inquiries |
| created_at | DATETIME(6) | Creation time |

Initial rule: one conversation per inquiry.

### Table: `messages`

Stores messages between inquiry participants.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| conversation_id | CHAR(36) | Foreign key to conversations |
| sender_id | CHAR(36) | Foreign key to users |
| message_content | TEXT | Message body |
| sent_at | DATETIME(6) | Sent time |
| read_at | DATETIME(6) | Nullable read time |

Rules:

- Only authorized conversation participants can read messages.
- Only participants can send messages.
- The backend must validate the sender's participation before saving a message.
- Do not expose another user's conversations.
- Message attachments are not included in the initial confirmed scope; add them only after the product owner approves their requirements.

## 4.9 Viewing Appointments

### Table: `appointments`

Stores property viewing requests and responses.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| inquiry_id | CHAR(36) | Foreign key to inquiries |
| requested_start_at | DATETIME(6) | Requested start time |
| requested_end_at | DATETIME(6) | Requested end time |
| appointment_status | VARCHAR(30) | Appointment status |
| meeting_location | VARCHAR(255) | Meeting location |
| seller_response | TEXT | Seller response |
| created_at | DATETIME(6) | Creation time |
| updated_at | DATETIME(6) | Last update time |

Possible statuses:

- `REQUESTED`
- `ACCEPTED`
- `DECLINED`
- `RESCHEDULE_PROPOSED`
- `CANCELLED`
- `COMPLETED`

One inquiry may have multiple appointment records over time.

The application must validate that the requested end time is later than the start time.

## 4.10 Notifications

### Table: `notifications`

Stores user notifications.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| user_id | CHAR(36) | Foreign key to users |
| notification_type | VARCHAR(60) | Notification category |
| title | VARCHAR(200) | Notification title |
| message | TEXT | Notification message |
| payload | JSON | Optional structured data |
| is_read | BOOLEAN | Read status |
| created_at | DATETIME(6) | Creation time |
| read_at | DATETIME(6) | Nullable read time |

Examples:

- Seller verification update.
- Property verification update.
- New inquiry.
- New message.
- Appointment response.
- Payment confirmation.
- Subscription expiry reminder.

Notification delivery failure must not undo successful payments or verification decisions.

## 4.11 Reports and Moderation

### Table: `reports`

Stores reports submitted by users.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| reporter_id | CHAR(36) | Foreign key to users |
| property_id | CHAR(36) | Nullable foreign key to properties |
| reported_user_id | CHAR(36) | Nullable foreign key to users |
| reason | VARCHAR(100) | Report reason |
| description | TEXT | Report details |
| report_status | VARCHAR(30) | Report status |
| resolution | TEXT | Administrative resolution |
| reviewer_id | CHAR(36) | Nullable foreign key to users |
| created_at | DATETIME(6) | Creation time |
| updated_at | DATETIME(6) | Last update time |

Possible statuses:

- `PENDING`
- `UNDER_REVIEW`
- `RESOLVED`
- `DISMISSED`

A report must identify the reported property or user according to the report type. Validate this rule in the backend.

## 4.12 Audit Logs

### Table: `audit_logs`

Records important administrative and system actions.

| Column | Suggested Type | Description |
|---|---|---|
| id | CHAR(36) | Primary key |
| actor_id | CHAR(36) | Nullable foreign key to users |
| action | VARCHAR(100) | Action performed |
| entity_type | VARCHAR(80) | Type of affected record |
| entity_id | CHAR(36) | Identifier of affected record |
| metadata | JSON | Safe additional information |
| created_at | DATETIME(6) | Action time |

Examples:

- User suspended.
- Seller verification approved.
- Property verification rejected.
- Subscription activated.
- Payment confirmed.
- Property listing suspended.

Audit logs should be append-only for normal application operations. Do not store passwords, access tokens, payment secrets, or unnecessary sensitive information.

# 5. Important Relationships

The following relationships must be represented through foreign keys.

| Parent | Child | Relationship |
|---|---|---|
| users | user_roles | One-to-many |
| roles | user_roles | One-to-many |
| users | seller_profiles | One-to-zero-or-one |
| seller_profiles | seller_verification_documents | One-to-many |
| users | subscriptions through seller_profiles | One-to-many |
| subscription_plans | subscriptions | One-to-many |
| seller_profiles | payments | One-to-many |
| subscriptions | payments | One-to-many |
| payments | payment_events | One-to-many |
| seller_profiles | properties | One-to-many |
| properties | property_images | One-to-many |
| properties | property_documents | One-to-many |
| properties | property_verifications | One-to-many |
| properties | property_inspections | One-to-many |
| users | favorites | One-to-many |
| properties | favorites | One-to-many |
| users | inquiries as buyer | One-to-many |
| seller_profiles | inquiries | One-to-many |
| properties | inquiries | One-to-many |
| inquiries | conversations | One-to-zero-or-one |
| conversations | messages | One-to-many |
| inquiries | appointments | One-to-many |
| users | notifications | One-to-many |
| users | reports as reporter | One-to-many |
| users | audit_logs as actor | One-to-many |

Important identifier rule:

- Use `users.id` for individual people acting as buyers, administrators, and inspectors.
- Use `seller_profiles.id` for records owned by a seller.
- Do not mix these two identifier types when defining foreign keys.

# 6. Entity Relationship Diagram

The following diagram illustrates the main database relationships. It is a conceptual overview, not a replacement for the detailed table definitions above.

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned
    USERS ||--o| SELLER_PROFILES : owns
    SELLER_PROFILES ||--o{ SELLER_VERIFICATION_DOCUMENTS : submits

    SELLER_PROFILES ||--o{ PROPERTIES : owns
    SELLER_PROFILES ||--o{ SUBSCRIPTIONS : has
    SUBSCRIPTION_PLANS ||--o{ SUBSCRIPTIONS : defines
    SELLER_PROFILES ||--o{ PAYMENTS : makes
    SUBSCRIPTIONS ||--o{ PAYMENTS : receives
    PAYMENTS ||--o{ PAYMENT_EVENTS : records

    PROPERTIES ||--o{ PROPERTY_IMAGES : contains
    PROPERTIES ||--o{ PROPERTY_DOCUMENTS : contains
    PROPERTIES ||--o{ PROPERTY_VERIFICATIONS : undergoes
    PROPERTIES ||--o{ PROPERTY_INSPECTIONS : receives
    USERS ||--o{ PROPERTY_INSPECTIONS : performs

    USERS ||--o{ FAVORITES : saves
    PROPERTIES ||--o{ FAVORITES : receives

    USERS ||--o{ INQUIRIES : creates
    SELLER_PROFILES ||--o{ INQUIRIES : receives
    PROPERTIES ||--o{ INQUIRIES : concerns
    INQUIRIES ||--o| CONVERSATIONS : creates
    CONVERSATIONS ||--o{ MESSAGES : contains
    USERS ||--o{ MESSAGES : sends
    INQUIRIES ||--o{ APPOINTMENTS : schedules

    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ REPORTS : submits
    USERS ||--o{ AUDIT_LOGS : performs
```

# 7. Database Constraints and Validation

Database constraints and backend validation must work together.

## 7.1 Primary Keys

Every main entity table must have a primary key.

## 7.2 Foreign Keys

Use foreign keys for relationships between tables.

Examples:

- `properties.seller_id` references `seller_profiles.id`.
- `favorites.buyer_id` references `users.id`.
- `inquiries.property_id` references `properties.id`.
- `messages.sender_id` references `users.id`.

## 7.3 Unique Constraints

At minimum, enforce:

- Unique email when present.
- Unique phone when present.
- Unique `(user_id, role_id)` in `user_roles`.
- Unique `seller_profiles.user_id`.
- Unique `(buyer_id, property_id)` in `favorites`.
- Unique `conversations.inquiry_id`.
- Unique `payments.transaction_reference`.
- Unique provider transaction IDs when available.
- Unique provider event IDs when the provider guarantees uniqueness.
- Unique role names and permission codes.

## 7.4 Check Constraints

Where supported by the selected MySQL version, use `CHECK` constraints for simple data rules.

Examples:

- Price must not be negative.
- Area size must be positive.
- Bedroom and bathroom counts must not be negative.
- Appointment end time must be later than start time.

Complex business rules must remain in backend services.

# 8. Indexing Strategy

Indexes are required to improve common searches and administrative queries.

Recommended indexes:

| Table | Column(s) | Reason |
|---|---|---|
| users | email | Login and account lookup |
| users | phone | Login and account lookup |
| user_roles | user_id, role_id | Role lookup |
| seller_profiles | user_id | Seller lookup |
| seller_verification_documents | seller_id, review_status | Seller review queue |
| subscriptions | seller_id, subscription_status | Seller subscription lookup |
| subscriptions | subscription_status, end_date | Expiry processing |
| payments | transaction_reference | Payment lookup |
| payments | payment_status, created_at | Payment monitoring |
| properties | seller_id | Seller property management |
| properties | listing_status, created_at | Public listing lookup |
| properties | city, property_type, listing_type | Property search |
| properties | price | Price filtering |
| properties | bedrooms, bathrooms | Property filtering |
| property_images | property_id, display_order | Ordered image retrieval |
| property_verifications | property_id, verification_status | Verification review |
| property_inspections | inspector_id, scheduled_at | Inspector schedule |
| favorites | buyer_id | Buyer's saved properties |
| inquiries | buyer_id, created_at | Buyer inquiry history |
| inquiries | seller_id, inquiry_status | Seller inquiry management |
| messages | conversation_id, sent_at | Conversation history |
| appointments | inquiry_id, appointment_status | Appointment management |
| appointments | requested_start_at | Appointment scheduling |
| notifications | user_id, is_read, created_at | Notification retrieval |
| reports | report_status, created_at | Admin report queue |
| audit_logs | actor_id, created_at | Audit history |
| audit_logs | entity_type, entity_id | Record history |

Avoid adding indexes to every column. Review actual SQL queries and use `EXPLAIN` when optimizing search performance.

# 9. Transactions and Critical Operations

The following operations must use database transactions.

## 9.1 Subscription Activation

When a payment is successfully verified:

1. Lock or safely identify the relevant payment record.
2. Confirm the payment has not already been processed.
3. Update the payment status.
4. Record the verified payment event.
5. Activate or extend the correct subscription.
6. Record the subscription status change.
7. Commit the transaction.

If any required database operation fails, roll back the transaction.

## 9.2 Property Publication

Before publishing a property, the backend must check:

1. The seller account is eligible.
2. Seller verification is approved.
3. Property verification is approved.
4. The subscription is eligible.
5. The seller has remaining listing capacity.
6. The property is not suspended or otherwise blocked.

Listing capacity must be enforced transactionally to prevent concurrent publishing requests from exceeding the seller's plan limit.

## 9.3 Payment Webhook Processing

- Validate the provider event.
- Prevent duplicate processing.
- Store the event.
- Update the payment and subscription in a transaction.
- Do not trust frontend payment success messages.

## 9.4 Other Operations

Use transactions where multiple related records must succeed or fail together, including:

- Creating an inquiry and its conversation.
- Saving a verification decision and its history.
- Updating appointment status and creating notifications.
- Suspending a property and recording the administrative action.

Notification delivery should not be part of a transaction whose success depends on an external email or SMS provider. Save the notification or an appropriate delivery task and process it separately.

# 10. Database Normalization

Use relational database normalization to reduce unnecessary duplication.

Target at least Third Normal Form (3NF) for the main transactional tables.

Examples:

- Store role definitions in `roles`, not as repeated role text in every user record.
- Store subscription plan definitions separately from subscriptions.
- Store property images separately from property details.
- Store messages separately from conversations.
- Store favorites separately from users and properties.
- Store payment events separately from payment records.

JSON columns may be used for genuinely flexible configuration or provider metadata. Do not use JSON as a substitute for normal relational tables when the data needs foreign keys, joins, uniqueness, or frequent filtering.

# 11. Data Retention and Deletion

The system must preserve important business and financial history.

Recommended initial policies:

- Do not hard-delete payment records.
- Do not hard-delete audit logs through normal application operations.
- Preserve historical subscription records.
- Preserve verification decisions and their history.
- Preserve inquiry and appointment history according to the approved retention policy.
- Remove or anonymize personal information only under an approved account-deletion and retention policy.
- Do not cascade-delete financial and audit records when a user account is deactivated.

Use soft deletion only where it has a clear business purpose. Define the final retention periods after the product owner confirms applicable legal and operational requirements.

# 12. File and Image Storage

Do not store uploaded property images and private documents as publicly accessible database URLs.

Use a file-storage abstraction in the backend.

The database stores:

- File identifier.
- Storage key.
- Related property or seller.
- Document or image type.
- Upload timestamp.
- Display order where relevant.
- Appropriate access metadata.

Storage rules:

- Public property images may be delivered through controlled public image delivery.
- Seller identity documents must remain private.
- Property evidence documents must remain private.
- Validate file size, extension, MIME type, and content.
- Never trust the filename supplied by a user.
- Do not store executable or unsafe uploads.
- Keep private storage keys out of public API responses.

# 13. SQL and JDBC Implementation Rules

The selected stack uses Java 25, Spring Boot, MySQL, and JDBC/Spring JdbcTemplate.

The AI development agent must follow these rules:

1. Use MySQL Connector/J.
2. Use JDBC or Spring JdbcTemplate for database access.
3. Use prepared statements or parameterized JdbcTemplate queries.
4. Never concatenate untrusted user input into SQL statements.
5. Keep SQL queries inside the Data Access layer.
6. Keep business rules inside the Business/Service layer.
7. Return domain objects or appropriate data-transfer objects to upper layers.
8. Use transactions through Spring transaction management where appropriate.
9. Handle SQL exceptions consistently.
10. Never expose database credentials to JavaFX or browser code.
11. Do not allow the JavaFX desktop application to connect directly to MySQL.
12. Do not allow the web frontend to connect directly to MySQL.

Spring Data JPA/Hibernate must not replace JDBC as the primary database access approach unless the lecturer explicitly approves the change.

# 14. Database Migration Management

Use Flyway to manage database schema changes.

Recommended folder structure:

```text
src/
└── main/
    └── resources/
        └── db/
            └── migration/
                ├── V1__create_user_and_role_tables.sql
                ├── V2__create_seller_tables.sql
                ├── V3__create_subscription_tables.sql
                ├── V4__create_payment_tables.sql
                ├── V5__create_property_tables.sql
                ├── V6__create_verification_tables.sql
                ├── V7__create_favorites_and_inquiries.sql
                ├── V8__create_messaging_and_appointments.sql
                ├── V9__create_notifications_and_reports.sql
                └── V10__create_audit_tables.sql
```

Migration rules:

- Never edit a migration that has already been applied to a shared database.
- Create a new migration for every schema change.
- Test migrations on a development database.
- Keep schema changes under Git version control.
- Use seed data for required initial roles and permissions.
- Do not put real user data, production credentials, or real payment information in seed scripts.

# 15. Initial Seed Data

The application needs initial system data.

Seed the following roles:

- BUYER
- SELLER
- ADMIN
- INSPECTOR

Seed the initial permission definitions and assign them to appropriate administrative roles.

Seed the free seller subscription plan with a maximum of one active published listing.

Paid subscription plans, prices, currency, and billing intervals must be configurable and must not be invented.

Do not create a default administrator with a hardcoded production password. Use a secure initial administrator setup process.

# 16. Development Phases

Implement the database in phases so the project remains manageable.

## Phase 1 — Core Accounts

Create:

- users
- roles
- user_roles
- admin_permissions
- role_permissions
- seller_profiles

Acceptance criteria:

- Users can register and log in.
- One user can have multiple roles.
- A user can create a seller profile.
- Role and permission relationships work correctly.

## Phase 2 — Seller Verification

Create:

- seller_verification_documents

Acceptance criteria:

- Sellers can submit verification evidence.
- Authorized administrators can review evidence.
- Verification status is stored correctly.

## Phase 3 — Subscription and Payment

Create:

- subscription_plans
- subscriptions
- payments
- payment_events

Acceptance criteria:

- Sellers can select plans.
- Payment records can be created and verified.
- Subscription history is preserved.
- Duplicate payment events cannot activate a subscription twice.

## Phase 4 — Property Management

Create:

- properties
- property_images
- property_documents
- property_verifications
- property_inspections

Acceptance criteria:

- Sellers can create and manage property drafts.
- Property images and private documents are stored using file keys.
- Verification and inspection history is preserved.
- Publication eligibility is enforced by the backend.

## Phase 5 — Buyer and Seller Communication

Create:

- favorites
- inquiries
- conversations
- messages
- appointments

Acceptance criteria:

- Buyers can save properties.
- Buyers can contact sellers.
- Conversations are linked to inquiries.
- Only authorized participants can access messages.
- Viewing appointments can be requested and managed.

## Phase 6 — Administration

Create:

- notifications
- reports
- audit_logs

Acceptance criteria:

- Users receive relevant notifications.
- Users can report suspicious activity.
- Administrators can manage reports.
- Important administrative actions are recorded.

# 17. Open Database Decisions

Do not guess the following decisions:

1. Final currency and supported currencies.
2. Final subscription plan prices and billing intervals.
3. Whether subscription auto-renewal will be supported.
4. Final payment provider and its integration requirements.
5. Exact seller verification document types.
6. Exact property document types.
7. Whether messaging will support file attachments in the first release.
8. Final account deletion and data retention policy.
9. Whether additional property categories or property attributes are required.
10. Final location hierarchy and supported launch regions.

Keep these decisions configurable where practical.

# 18. Instructions to the AI Development Agent

Before implementing the database:

1. Read `PROJECT_REQUIREMENTS.md`.
2. Read `TECH_STACK.md`.
3. Read `ARCHITECTURE.md`.
4. Read `SYSTEM_DESIGN_AND_WORKFLOWS.md`.
5. Read this `DATABASE_DESIGN.md`.
6. Check the lecturer's required architecture and database requirements.
7. Inspect the existing project structure and Maven configuration.
8. Identify any conflicts between the documents and report them before making major changes.

During implementation:

- Follow the approved MySQL schema.
- Use JDBC/Spring JdbcTemplate.
- Use Flyway migrations.
- Maintain foreign keys and constraints.
- Implement database access through the Data Access layer.
- Keep SQL out of JavaFX controllers and web controllers.
- Use transactions for critical operations.
- Add indexes based on expected queries.
- Test database operations.
- Do not invent unresolved business rules.
- Do not create all modules at once.
- Implement one development phase at a time.
- Do not commit or push the entire project at once. Follow the feature-by-feature workflow defined in the GitHub and deployment documentation.

---

# 19. Development-Only Demo Seed Dataset Notes

- Flyway `V1`–`V7` schemas remain unmodified; demo records are never embedded in migrations with hardcoded credentials.
- Under Spring profile `dev` (`--spring.profiles.active=dev`) and with `BETNET_DEMO_SELLER_PASSWORD` set in the environment, `DemoSeedRunner` idempotently populates:
  - One `COMPANY` demo seller (`seller12@gmail.com` / `"Bet Net Demo Seller"`) hashed with BCrypt and email-verified via dev verification flow; when an active `ADMIN` user exists, the runner approves the seller via `SellerService.decideVerification` and activates an eligible subscription via `PaymentService` (`SANDBOX_TEST`).
  - Eighteen researched Ethiopian property listings owned solely by that demo seller (`5` houses, `4` apartments, `3` townhouses using `PropertyType.HOUSE`, `3` land listings, `2` commercial properties, `1` rental apartment): `10` approved and `PUBLISHED`, `4` `PENDING_REVIEW`, `3` `DRAFT`s, and `1` `REJECTED` (preserving separate `property_verifications` records and audit entries).
  - All 18 unique sample image sources and attributions are documented in `backend/src/main/resources/demo-media/ATTRIBUTION.md`.

**The database must support the complete marketplace, but implementation must proceed incrementally.**