# API DESIGN — REAL ESTATE MARKETPLACE

**Document:** `API_DESIGN.md`  
**Version:** 1.0  
**Status:** Initial API specification  
**Backend:** Java 25 + Spring Boot  
**Communication:** REST API over HTTP/HTTPS  
**Data Format:** JSON  
**Architecture:** Modified Layered and Clean Architecture

---

# 1. Purpose

This document defines how the JavaFX desktop application and web application communicate with the shared Spring Boot backend.

The API provides access to the marketplace's business functionality, including:

- Authentication and account management.
- User profiles and roles.
- Seller registration and verification.
- Property management.
- Property verification and inspection.
- Subscription management.
- Payment processing.
- Property search and discovery.
- Favorites.
- Inquiries and messaging.
- Viewing appointments.
- Notifications.
- Administration and reporting.

Both applications must use the same backend services and business rules.

# 2. API Architecture

## 2.1 Communication Structure

```mermaid
flowchart TD
    A[JavaFX Desktop Application] --> C[Spring Boot REST API]
    B[Web Application] --> C
    C --> D[Controller Layer]
    D --> E[Business / Service Layer]
    E --> F[Data Access Layer]
    F --> G[(MySQL Database)]
```

The JavaFX desktop application and web application must never connect directly to MySQL.

All database operations must go through the backend.

## 2.2 API Base URL

Development:

```text
http://localhost:8080/api/v1
```

Production:

```text
https://your-domain.com/api/v1
```

The production domain must be configured during deployment.

## 2.3 API Versioning

Use URL-based versioning.

Initial version:

```text
/api/v1/
```

Example:

```text
GET /api/v1/properties
```

Do not introduce a new API version for ordinary backward-compatible changes.

# 3. API Design Standards

Follow these conventions:

1. Use REST-style resource endpoints.
2. Use HTTP methods according to their purpose.
3. Use JSON for request and response bodies.
4. Use plural resource names.
5. Use UUIDs for resource identifiers.
6. Use consistent response structures.
7. Validate all incoming requests.
8. Return meaningful HTTP status codes.
9. Apply authorization on the backend.
10. Never expose internal database credentials or private information.
11. Use pagination for large collections.
12. Use HTTPS in production.

## 3.1 HTTP Methods

| Method | Purpose | Example |
|---|---|---|
| GET | Retrieve information | Get properties |
| POST | Create a resource or perform an action | Create property |
| PUT | Replace a resource | Update complete profile |
| PATCH | Partially update a resource | Update listing status |
| DELETE | Remove a resource where permitted | Remove favorite |

## 3.2 Standard Response Format

Successful response example:

```json
{
  "success": true,
  "message": "Property retrieved successfully",
  "data": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "title": "Modern Family House",
    "price": 4500000,
    "currency": "ETB"
  }
}
```

The example currency is illustrative only. The final currency must be confirmed by the product owner.

For paginated responses:

```json
{
  "success": true,
  "message": "Properties retrieved successfully",
  "data": {
    "items": [],
    "page": 0,
    "size": 10,
    "totalElements": 100,
    "totalPages": 10
  }
}
```

# 4. Error Handling

Use a consistent error response.

Example:

```json
{
  "success": false,
  "message": "Validation failed",
  "errors": [
    {
      "field": "price",
      "message": "Price must be greater than zero"
    }
  ],
  "timestamp": "2026-12-16T12:00:00Z"
}
```

Do not expose stack traces, SQL queries, database credentials, or internal implementation details to clients.

## 4.1 HTTP Status Codes

| Status | Meaning |
|---|---|
| 200 | Request successful |
| 201 | Resource created |
| 204 | Successful request with no response body |
| 400 | Invalid request |
| 401 | Authentication required or invalid |
| 403 | Permission denied |
| 404 | Resource not found |
| 409 | Conflict with existing resource or state |
| 422 | Validation or business-rule failure, if adopted consistently |
| 429 | Too many requests |
| 500 | Internal server error |
| 503 | Service temporarily unavailable |

Use status codes consistently across all modules.

# 5. Authentication and Authorization

## 5.1 Authentication Endpoints

Base path:

```text
/api/v1/auth
```

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/register` | Register a user (with password confirmation and `BUYER`/`SELLER`/`BUYER_AND_SELLER` selection) |
| POST | `/verify-email` | Verify account email using single-use token (`PENDING_VERIFICATION` -> `ACTIVE`) |
| POST | `/resend-verification` | Re-issue a single-use email verification token |
| POST | `/login` | Authenticate an active user (establishes session for Web and Desktop) |
| POST | `/logout` | End the authenticated session |
| GET | `/me` | Get the current user's account |
| GET | `/csrf` | Retrieve active CSRF token for session-backed REST clients |
| POST | `/forgot-password` | Request password recovery |
| POST | `/reset-password` | Reset a password |

Authentication implementation must follow `SECURITY.md`.

Use secure server-managed sessions or another approved authentication mechanism.

For browser requests, apply appropriate CSRF protection when using cookie-based authentication.

For JavaFX, use a secure authentication flow and protect credentials and session information.

Never store plain-text passwords or expose password hashes through API responses.

## 5.2 Authorization Rules

| Role | Main access |
|---|---|
| Guest | Browse public properties |
| Buyer | Favorites, inquiries, messages, appointments |
| Seller | Buyer features plus seller management |
| Inspector | Assigned inspections and inspection reports |
| Admin | Administrative operations based on permissions |

A user may have both buyer and seller roles.

The backend must check both role permissions and access to the specific resource.

Examples:

- A seller cannot edit another seller's property.
- A buyer cannot read another buyer's private inquiries.
- A user cannot access another conversation unless they are an authorized participant.
- An inspector can access only assigned inspections.
- An administrator can access only operations permitted by their assigned permissions.

# 6. User and Profile APIs

Base path:

```text
/api/v1/users
```

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/me` | Retrieve current profile |
| PATCH | `/me` | Update current profile |
| POST | `/me/change-password` | Change password for authenticated account |
| POST | `/me/become-seller` | Grant `SELLER` role on existing buyer account |
| GET | `/{userId}` | Retrieve permitted public user information |
| POST | `/me/seller-profile` | Create seller profile |
| GET | `/me/seller-profile` | Retrieve seller profile |
| PATCH | `/me/seller-profile` | Update seller profile |

Do not expose private user information through public profile endpoints.

# 7. Seller Verification APIs

Base path:

```text
/api/v1/seller-verifications
```

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/requirements` | Retrieve configurable required documents per seller category (`OWNER`, `AUTHORIZED_REPRESENTATIVE`, `AGENT`, `COMPANY`) |
| GET | `/me/requirements` | Retrieve current seller's checklist of required vs. uploaded documents |
| POST | `/documents` | Submit private verification document |
| POST | `/submit` | Submit completed seller verification application (`PENDING`) |
| GET | `/me` | Retrieve own verification status |
| GET | `/me/documents` | Retrieve own submitted documents |
| GET | `/me/history` | Retrieve own chronological verification decision history |
| GET | `/admin/pending` | List pending seller reviews |
| GET | `/{verificationId}` | Retrieve permitted verification details, documents, and history |
| PATCH | `/{verificationId}/decision` | Approve, reject, or request additional information |

Administrative decisions must require the appropriate permissions.

Private verification documents must never be returned as public URLs.

# 8. Subscription APIs

Base path:

```text
/api/v1/subscriptions
```

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/plans` | Retrieve available plans |
| POST | `/` | Create or request a subscription |
| GET | `/me` | Retrieve current seller subscription |
| GET | `/me/history` | Retrieve subscription history |
| POST | `/{subscriptionId}/renew` | Request renewal |
| POST | `/{subscriptionId}/cancel` | Request cancellation, where supported |

Subscription operations must validate:

- Plan availability.
- Seller eligibility.
- Billing information.
- Subscription status.
- Payment confirmation where required.

Do not trust subscription status supplied by a frontend.

# 9. Payment APIs

Base path:

```text
/api/v1/payments
```

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/initiate` | Initiate payment |
| GET | `/{paymentId}` | Retrieve payment status |
| POST | `/{paymentId}/sandbox-verify` | Trigger sandbox verification outcome (test mode only) |
| GET | `/me/history` | Retrieve payment history |
| POST | `/webhooks/{provider}` | Receive provider payment events |

Important rules:

- Payment amounts must be calculated or validated by the backend.
- Do not accept a frontend success message as payment confirmation.
- Verify payment through the trusted payment provider.
- Validate webhook signatures or equivalent provider verification.
- Prevent duplicate payment processing.
- Use idempotency controls.
- Never expose payment provider secret keys.
- Payment provider selection remains a pending product decision.

# 10. Property APIs

Base path:

```text
/api/v1/properties
```

## 10.1 Public Property Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/` | Search published properties |
| GET | `/{propertyId}` | View public property details |
| GET | `/{propertyId}/similar` | Retrieve similar public properties |
| GET | `/sellers/{userId}` | Retrieve public verified seller catalog and active listings |
| GET | `/images/{imageId}/file` | Serve public property gallery image bytes |

Search parameters may include:

```text
?page=0
&size=10
&city=Addis Ababa
&propertyType=HOUSE
&listingType=FOR_SALE
&minPrice=1000000
&maxPrice=5000000
&bedrooms=3
&sort=newest
```

These are examples, not a finalized list of supported filters.

Only properties satisfying public visibility rules may appear in search results.

## 10.2 Seller Property Management

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/` | Create property draft |
| GET | `/my-listings` | Retrieve seller's properties |
| GET | `/my-listings/{propertyId}` | Retrieve seller's property |
| GET | `/seller-stats` | Retrieve seller portfolio summary metrics |
| PUT | `/{propertyId}` | Update property |
| DELETE | `/{propertyId}` | Delete draft where permitted |
| POST | `/{propertyId}/submit` | Submit property for review |
| PATCH | `/{propertyId}/status` | Request an allowed status change |
| POST | `/{propertyId}/images` | Upload property image |
| DELETE | `/images/{imageId}` | Remove property image |
| PATCH | `/images/reorder` | Change image order |
| POST | `/{propertyId}/documents` | Upload supporting document |
| GET | `/documents/{documentId}/download` | Download permitted supporting property document |

The backend must verify that the authenticated seller owns the property.

Do not allow sellers to directly set a property to an approved or published state without passing the required checks.

# 11. Property Verification and Inspection APIs

Base path:

```text
/api/v1/property-verifications
```

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/admin/pending` | Retrieve pending reviews |
| GET | `/{verificationId}` | Retrieve verification details |
| PATCH | `/{verificationId}/decision` | Record review decision |
| POST | `/{propertyId}/request-information` | Request additional evidence |

Base path:

```text
/api/v1/inspections
```

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/my-assignments` | Inspector's assignments |
| GET | `/{inspectionId}` | Retrieve inspection details |
| POST | `/` | Create inspection assignment |
| PATCH | `/{inspectionId}/schedule` | Schedule inspection |
| POST | `/{inspectionId}/report` | Submit inspection report (supports multipart evidence upload) |
| GET | `/{inspectionId}/report` | Retrieve permitted inspection report |
| GET | `/{inspectionId}/evidence/{index}` | Download permitted inspection evidence attachment |

Only authorized administrators may assign inspections and make final property-verification decisions.

Inspectors may submit findings but must not automatically approve the property.

# 12. Favorites APIs

Base path:

```text
/api/v1/favorites
```

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/` | Retrieve buyer's favorites |
| POST | `/{propertyId}` | Add favorite |
| DELETE | `/{propertyId}` | Remove favorite |

Only authenticated users with the appropriate buyer access may manage their favorites.

Prevent duplicate favorites.

# 13. Inquiry and Messaging APIs

## 13.1 Inquiry Endpoints

Base path:

```text
/api/v1/inquiries
```

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/` | Create property inquiry |
| GET | `/my` | Retrieve current user's inquiries |
| GET | `/{inquiryId}` | Retrieve permitted inquiry details |
| PATCH | `/{inquiryId}/status` | Update inquiry status |

When creating an inquiry, the backend must verify:

- The buyer is authenticated.
- The property exists.
- The property is eligible for public contact.
- The seller is associated with the property.

## 13.2 Conversation Endpoints

Base path:

```text
/api/v1/conversations
```

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/` | Retrieve permitted conversations |
| GET | `/{conversationId}` | Retrieve conversation |
| GET | `/{conversationId}/messages` | Retrieve messages |
| POST | `/{conversationId}/messages` | Send a message |
| PATCH | `/{conversationId}/messages/{messageId}/read` | Mark a message as read |

Only the inquiry participants may access the associated conversation.

Message attachments and real-time messaging technology require further approval before implementation.

# 14. Appointment APIs

Base path:

```text
/api/v1/appointments
```

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/` | Request property viewing |
| GET | `/my` | Retrieve current user's appointments |
| GET | `/{appointmentId}` | Retrieve appointment details |
| PATCH | `/{appointmentId}/respond` | Accept, decline, or propose another time |
| PATCH | `/{appointmentId}/cancel` | Cancel appointment |
| PATCH | `/{appointmentId}/complete` | Mark appointment completed |

The backend must verify that the authenticated user is authorized to manage the appointment.

Final cancellation and rescheduling policies remain pending product-owner approval.

# 15. Notification APIs

Base path:

```text
/api/v1/notifications
```

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/` | Retrieve user notifications |
| GET | `/unread-count` | Retrieve unread notification count |
| PATCH | `/{notificationId}/read` | Mark notification as read |
| PATCH | `/read-all` | Mark all notifications as read |

Users must only access their own notifications.

# 16. Administration APIs

Base path:

```text
/api/v1/admin
```

Possible endpoints:

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/dashboard` | Administrative dashboard data |
| GET | `/users` | Search and manage users |
| PATCH | `/users/{userId}/status` | Suspend or activate account |
| POST | `/users/{userId}/roles` | Assign permitted role to user (`PERM_MANAGE_USERS`) |
| DELETE | `/users/{userId}/roles/{roleName}` | Revoke permitted role from user (`PERM_MANAGE_USERS`) |
| GET | `/properties/pending` | Review pending properties |
| GET | `/subscriptions` | Monitor subscriptions |
| GET | `/payments` | Monitor payments |
| GET | `/reports` | Retrieve user reports |
| PATCH | `/reports/{reportId}/resolve` | Resolve report |
| GET | `/audit-logs` | View authorized audit records |

Apply permission checks to every administrative operation.

Do not give every administrator unrestricted access.

# 17. Pagination, Sorting, and Filtering

Collection endpoints must support pagination where appropriate.

Recommended parameters:

```text
?page=0&size=10&sort=createdAt,desc
```

Rules:

- Default page: `0`.
- Default size: `10`.
- Set a reasonable maximum page size.
- Validate page and size values.
- Use stable sorting.
- Do not return unlimited database records.
- Validate filter values before building database queries.

# 18. File Upload API Rules

File uploads should use multipart form requests.

Example:

```text
POST /api/v1/properties/{propertyId}/images
Content-Type: multipart/form-data
```

Requirements:

- Validate file type and actual content.
- Enforce configurable file-size limits.
- Generate safe storage identifiers.
- Do not trust original filenames.
- Keep private documents protected.
- Verify resource ownership and upload permissions.
- Do not expose private storage locations.

# 19. Security Requirements

All endpoints must follow `SECURITY.md`.

Minimum requirements:

1. Use HTTPS in production.
2. Authenticate protected requests.
3. Apply role-based authorization.
4. Apply resource-level authorization.
5. Validate all input.
6. Use parameterized SQL through the Data Access layer.
7. Protect against CSRF where applicable.
8. Configure CORS for trusted origins.
9. Apply rate limits to sensitive endpoints.
10. Secure password recovery.
11. Protect payment webhooks.
12. Avoid leaking personal or private information.
13. Log security-relevant events without recording secrets.
14. Never expose internal exception details to clients.

# 20. API Documentation and Testing

Use OpenAPI documentation through a compatible Spring Boot integration, such as Springdoc OpenAPI, after confirming compatibility with the selected Spring Boot version.

Provide:

- Endpoint descriptions.
- Request parameters.
- Request examples.
- Response examples.
- Authentication requirements.
- Expected error responses.
- Role and permission requirements.

Testing must include:

- Successful requests.
- Invalid input.
- Unauthorized access.
- Forbidden access.
- Missing resources.
- Duplicate operations.
- Business-rule violations.
- Database failure handling.
- Payment webhook validation.
- Resource ownership checks.

Use JUnit 5, Mockito, and Spring Boot Test as defined in `TECH_STACK.md`.

# 21. Development Phases

Implement APIs incrementally.

## Phase 1 — Authentication and Accounts

- Registration.
- Login and logout.
- Current user.
- User profile.
- Roles and seller profile.

## Phase 2 — Seller Verification

- Document submission.
- Verification status.
- Administrative review.

## Phase 3 — Subscriptions and Payments

- Plan retrieval.
- Subscription creation.
- Payment initiation.
- Payment verification.
- Subscription activation and history.

## Phase 4 — Properties

- Property creation and editing.
- Image upload.
- Document upload.
- Property submission.
- Public property search.

## Phase 5 — Verification and Inspection

- Property review.
- Inspection assignment.
- Inspection report.
- Publication eligibility.

## Phase 6 — Buyer and Seller Communication

- Favorites.
- Inquiries.
- Conversations.
- Messages.
- Appointments.

## Phase 7 — Administration

- Dashboard.
- Notifications.
- Reports.
- Moderation.
- Audit logs.

Each phase must be tested before moving to the next.

# 22. Instructions to the AI Development Agent

Before implementing any API:

1. Read `PROJECT_REQUIREMENTS.md`.
2. Read `TECH_STACK.md`.
3. Read `ARCHITECTURE.md`.
4. Read `DATABASE_DESIGN.md`.
5. Read `SECURITY.md`.
6. Read `API_DESIGN.md`.
7. Inspect the existing project structure.
8. Follow the lecturer's required architecture.

During development:

- Keep controllers thin.
- Keep business rules inside services.
- Keep SQL inside the Data Access layer.
- Use DTOs for API requests and responses.
- Do not expose database entities directly as API responses.
- Validate ownership and permissions.
- Use consistent error handling.
- Add tests for every implemented feature.
- Keep both applications compatible with the same API.
- Implement only the current development phase.
- Do not create placeholder endpoints that pretend to implement unfinished functionality.
- Do not change the approved technology stack without permission.
- Do not commit or push the entire project at once. Follow feature-by-feature Git commits.

**The API is the communication contract between the two applications and the shared backend. Changes to this contract must be deliberate and tested.**