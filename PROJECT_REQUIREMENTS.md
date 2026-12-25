# PROJECT REQUIREMENTS
## Real Estate Marketplace Management System

**Document:** PROJECT_REQUIREMENTS.md  
**Version:** 1.0  
**Status:** Initial Requirements Specification  
**Project Type:** University Advanced Programming Assignment  
**Primary Language:** Java 25  
**Database:** MySQL  

---

# 1. PROJECT OVERVIEW

## 1.1 Project Description

The Real Estate Marketplace Management System is a two-sided online marketplace designed to connect people who want to buy properties with individuals or organizations who want to sell or advertise properties.

The platform provides buyers with tools to discover properties, communicate with sellers, save favorites, and arrange property viewings.

It provides sellers with tools to create property listings, manage advertisements, submit verification documents, manage subscriptions, and communicate with potential buyers.

The platform also provides administrative functionality for managing users, verifying sellers and properties, reviewing evidence, assigning physical inspections, managing subscriptions, monitoring payments, and maintaining marketplace quality.

The system will consist of two integrated applications:

1. Desktop Application.
2. Web Application.

Both applications will share the same backend business logic and MySQL database.

## 1.2 Project Objectives

The main objectives are:

- Develop a centralized real estate marketplace.
- Make property discovery easier for buyers.
- Allow sellers to advertise and manage properties.
- Establish trust through seller and property verification.
- Provide subscription-based services for sellers.
- Facilitate communication between buyers and sellers.
- Support property viewing appointments.
- Provide administrative control over marketplace activities.
- Maintain reliable and secure database operations.
- Apply Object-Oriented Programming principles.
- Implement the lecturer's Modified Layered and Clean Architecture.
- Demonstrate integration between desktop and web applications.

## 1.3 Problem Statement

Traditional property advertising and discovery can involve fragmented information, limited verification, inefficient communication, and difficulty managing property advertisements.

Buyers may struggle to find reliable property information, while sellers may lack an organized platform to advertise and manage their listings.

The proposed system addresses these challenges by providing a centralized marketplace with structured property information, seller verification, property evidence review, communication tools, and administrative management.

---

# 2. PROJECT SCOPE

## 2.1 In-Scope Features

The system will support the following major capabilities:

- User registration and authentication.
- Buyer and seller account capabilities.
- Seller profile management.
- Seller identity and authorization verification.
- Property creation and management.
- Property image and document management.
- Property verification and approval.
- Physical inspection management for selected properties.
- Seller subscription management.
- Online subscription payments.
- Property browsing and searching.
- Property filtering and sorting.
- Favorite property management.
- Buyer-seller inquiries.
- In-app messaging.
- Property viewing appointments.
- Notifications.
- User and listing reports.
- Administrative dashboards.
- Audit logging and operational reports.

## 2.2 Out-of-Scope Responsibilities

The platform is a marketplace and communication facilitator.

It will NOT:

- Act as the buyer's or seller's real estate agent.
- Negotiate property prices on behalf of users.
- Collect a percentage commission from property sales.
- Manage the legal transfer of property ownership.
- Guarantee legal ownership based solely on uploaded documents.

Buyers and sellers negotiate directly and independently.

---

# 3. USER ROLES AND PERMISSIONS

The system must support different users with appropriate permissions.

## 3.1 Buyer

A buyer is a person interested in discovering and purchasing properties.

Responsibilities and capabilities:

- Browse published properties.
- Search properties by location.
- Filter properties by price and characteristics.
- View property details and photos.
- View seller profiles and verification indicators.
- Save properties to favorites.
- Contact sellers.
- Create inquiries.
- Exchange messages with sellers.
- Request property viewings.
- Track inquiries and appointments.
- Report suspicious properties or users.

Buyers can use marketplace discovery and contact features without purchasing a subscription.

## 3.2 Seller

A seller is an individual or organization advertising properties.

Seller types:

- Owner.
- Authorized Representative.
- Real Estate Agent.

Responsibilities and capabilities:

- Register an account.
- Create and manage a seller profile.
- Submit identity and authorization documents.
- View verification status.
- Select subscription plans.
- Complete payments for paid plans.
- Create property drafts.
- Upload property images.
- Upload supporting property documents.
- Submit properties for verification.
- Respond to requests for additional information.
- Manage approved listings.
- Receive buyer inquiries.
- Communicate with buyers.
- Arrange property viewings.
- Mark properties as sold or unavailable.
- Renew subscriptions.

A seller may also use the platform as a buyer through the same account.

## 3.3 Administrator

An administrator manages and supervises marketplace operations.

Responsibilities and capabilities:

- Access the administrative dashboard.
- Manage user accounts.
- Review seller verification submissions.
- Approve or reject seller verification.
- Request additional seller information.
- Review property submissions.
- Approve or reject property verification.
- Request additional property evidence.
- Decide whether physical inspection is required.
- Assign inspectors.
- Review inspection reports.
- Manage subscription plans.
- Monitor payment records.
- Suspend inappropriate listings.
- Review user and property reports.
- Monitor marketplace activities.
- Generate administrative reports.
- Review audit logs.

Administrative permissions must be based on assigned roles and responsibilities. Not every administrator should automatically have access to every private record.

## 3.4 Inspector

An inspector is an authorized user responsible for conducting assigned physical property inspections.

Capabilities:

- View assigned inspections.
- View relevant property information.
- Record scheduled inspection dates.
- Submit inspection findings.
- Record inspection results.
- Upload supporting photographs or evidence.
- Submit inspection reports.

The authorized administrator makes the platform's final property verification decision unless specific delegated permissions are approved.

## 3.5 Account and Role Rules

- A user must have one account.
- A user may hold multiple roles concurrently (for example, Buyer and Seller, or Staff/Admin alongside marketplace access).
- Buyer, seller, inspector, and administrator capabilities share one unified authentication system rather than separate account stores.
- Both the Thymeleaf web application and the JavaFX desktop application must present role-appropriate workspaces derived from the authenticated user's roles and assigned administrative permissions.
- Administrative and inspector permissions must be strictly enforced by the backend regardless of which client application is used.
- Users must not access information belonging to other users without authorization.

---

# 4. FUNCTIONAL REQUIREMENTS

Functional requirements describe what the system must do.

## FR-01: User Authentication and Account Management

The system shall:

- Allow users to register with full name, email, optional phone, password, password confirmation, and initial role selection (`Buyer`, `Seller`, or `Buyer + Seller`).
- Enforce email verification via single-use hashed verification tokens (`PENDING_VERIFICATION` -> `ACTIVE`) before accessing authenticated buyer/seller dashboards, without requiring admin approval for buyers.
- Allow existing buyers to become sellers (`Become a Seller`) on their single account without creating duplicate accounts.
- Allow registered users to log in, log out, reset forgotten passwords, and update their profiles.
- Store passwords securely using password hashing.
- Support role-based authorization and secure workspace switching.
- Prevent unauthorized access to protected resources.
- Allow authorized administrators to manage user accounts.

## FR-02: Seller Profile and Verification

The system shall:

- Allow registered users to create seller profiles (`OWNER`, `AUTHORIZED_REPRESENTATIVE`, `AGENT`, and `COMPANY`).
- Allow sellers to submit configurable required identity, ownership, authorization, or business registration documents stored privately.
- Allow sellers to submit their seller verification application explicitly once required document types are uploaded.
- Allow sellers to view verification status, reviewer feedback, and chronological verification history.
- Allow authorized reviewers to approve seller verification, reject submissions with a required reason, or request additional information with a required reason.
- Allow sellers to resubmit requested evidence.
- Maintain verification history and audit logs.

Seller verification statuses support:

- `NOT_SUBMITTED`
- `PENDING`
- `UNDER_REVIEW`
- `APPROVED`
- `REJECTED`
- `REQUIRES_MORE_INFORMATION` (displayed as *More info required*)

Seller verification must be independent of property verification.

## FR-03: Subscription Management

The system shall:

- Provide configurable seller subscription plans.
- Support a free seller plan.
- Support paid subscription plans.
- Allow administrators to configure plan names.
- Allow administrators to configure plan prices and currencies.
- Allow administrators to configure billing periods.
- Allow administrators to configure active listing limits.
- Allow administrators to configure plan features.
- Allow sellers to view available plans.
- Allow sellers to select plans.
- Track subscription activation and expiry.
- Support subscription renewal.
- Maintain subscription history.

Initial proposed plans:

| Plan | Initial listing allowance |
|---|---:|
| Basic | 1 active published property |
| Standard | 5 active published properties |
| Professional | 20 active published properties |

The Standard and Professional limits are initial examples and must remain configurable.

The Basic plan must allow one active published listing.

The system must not hardcode subscription prices or paid-plan limits into application logic.

## FR-04: Subscription Expiry and Grace Period

The system shall:

- Track subscription expiry dates.
- Send reminders seven days before expiry.
- Send reminders one day before expiry.
- Apply a seven-day grace period after paid subscription expiry.
- Keep existing eligible listings visible during the grace period.
- Block new publishing during the grace period.
- Restrict applicable premium features during the grace period.
- Hide paid-plan listings after the grace period.
- Preserve hidden property records.
- Re-evaluate listing eligibility after renewal.
- Preserve historical subscription records.

Renewal must not automatically restore sold, rejected, suspended, unavailable, or otherwise ineligible properties.

The free plan's one-listing entitlement must remain available while the seller and listing satisfy platform rules.

## FR-05: Payment Management

The system shall:

- Allow sellers to initiate payment for paid subscription plans.
- Create a payment record before initiating a payment.
- Generate unique transaction references.
- Store payment amounts and currencies.
- Store payment provider information.
- Track payment statuses.
- Verify successful payments through a trusted backend process.
- Activate subscriptions only after successful payment verification.
- Preserve payment history.
- Handle duplicate payment callbacks safely.
- Prevent the same successful payment event from activating or extending a subscription more than once.
- Notify sellers about payment results.

Payment statuses should support:

- PENDING
- SUCCESSFUL
- FAILED
- CANCELLED
- REFUNDED

The final payment provider has not yet been selected.

A real payment gateway integration is intended. If provider access is unavailable during academic development, a clearly identified simulated payment implementation may be used for testing. A simulated payment must never be presented as a real financial transaction.

## FR-06: Property Management

The system shall:

- Allow eligible sellers to create property drafts.
- Allow sellers to edit their property information.
- Allow sellers to view their properties.
- Allow sellers to submit properties for verification.
- Allow sellers to manage eligible published properties.
- Allow sellers to mark properties as sold.
- Allow sellers to mark properties as unavailable.
- Allow authorized administrators to suspend inappropriate listings.

Property information should include:

- Property title.
- Description.
- Property type.
- Listing purpose, such as sale or rental.
- Price.
- Currency.
- Region.
- City.
- Sub-city or locality.
- Address or location details.
- GPS coordinates where available.
- Bedrooms where relevant.
- Bathrooms where relevant.
- Land size where relevant.
- Building size where relevant.
- Property images.
- Optional video.
- Seller reference.
- Creation and modification timestamps.

The system should support different property types, including:

- Residential houses.
- Apartments.
- Land.
- Commercial properties.
- Other configurable property categories.

## FR-07: Property Verification

The system shall:

- Allow sellers to submit property evidence.
- Allow administrators to review property information.
- Allow administrators to review property images and documents.
- Allow administrators to approve property submissions.
- Allow administrators to reject property submissions with a reason.
- Allow administrators to request additional evidence.
- Allow sellers to respond to evidence requests.
- Maintain property verification history.
- Support re-verification when important property information changes.

Property verification statuses should support:

- PENDING
- UNDER_REVIEW
- APPROVED
- REJECTED
- MORE_INFORMATION_REQUIRED

Seller verification and property verification must remain independent.

## FR-08: Physical Inspection Management

The system shall:

- Allow authorized administrators to decide whether physical inspection is required.
- Allow administrators to assign inspectors.
- Allow inspectors to view assigned properties.
- Allow inspectors to record scheduled inspection dates.
- Allow inspectors to record actual inspection dates.
- Allow inspectors to submit findings.
- Allow inspectors to record inspection results.
- Allow inspectors to upload supporting evidence.
- Allow administrators to review inspection reports.
- Maintain inspection history.

Physical inspection is required only for selected or risk-based cases, not automatically for every property.

## FR-09: Property Publication and Visibility

A property must not become publicly visible simply because it has been created or paid for.

The backend must verify all applicable publication conditions.

A property may be published only when:

1. The seller account is active.
2. Seller identity/authorization verification is approved.
3. Property verification is approved.
4. Any required physical inspection is completed and accepted.
5. The seller has an eligible subscription plan.
6. The seller has not exceeded the plan's listing capacity.
7. The property is not sold, unavailable, rejected, suspended, or otherwise blocked.

The system must enforce these rules in the backend, not only through frontend controls.

The following concepts must be maintained independently:

- Seller verification status.
- Property verification status.
- Subscription status.
- Listing status.
- Public visibility status.

## FR-10: Property Search and Discovery

The system shall:

- Display publicly published properties.
- Allow users to search by location.
- Allow users to filter by price range.
- Allow users to filter by property type.
- Allow users to filter by bedrooms and bathrooms where relevant.
- Allow users to filter by property size where relevant.
- Allow users to sort search results.
- Support pagination.
- Display property photographs.
- Display property details.
- Display applicable seller and property verification indicators.

Search results must only contain properties eligible for public visibility.

## FR-11: Favorites Management

The system shall:

- Allow authenticated buyers to save properties.
- Allow buyers to view saved properties.
- Allow buyers to remove properties from favorites.
- Prevent duplicate favorite records for the same user and property.

## FR-12: Inquiry Management

The system shall:

- Allow buyers to contact sellers.
- Create inquiries associated with the buyer, seller, and property.
- Allow buyers to view their inquiries.
- Allow sellers to view received inquiries.
- Allow sellers to respond to inquiries.
- Allow inquiry status updates.
- Maintain inquiry history and timestamps.

Suggested inquiry lifecycle:

NEW → RESPONDED → INTERESTED → VIEWING_SCHEDULED → NEGOTIATING → COMPLETED

Additional statuses:

- UNSUCCESSFUL
- CLOSED

The system records reported outcomes. It does not independently verify that a private property sale has legally completed.

## FR-13: Messaging

The system shall:

- Support in-app conversations between buyers and sellers.
- Associate conversations with inquiries.
- Allow conversation participants to send messages.
- Store message content.
- Store sender information.
- Store sent timestamps.
- Support read timestamps.
- Restrict conversations to authorized participants.
- Prevent unrelated users from accessing conversations.
- Provide appropriate abuse-reporting and moderation mechanisms.

Messaging attachments and real-time communication requirements remain to be finalized.

## FR-14: Viewing Appointment Management

The system shall:

- Allow buyers to request property viewings.
- Allow buyers to propose a date and time.
- Allow sellers to accept viewing requests.
- Allow sellers to decline viewing requests.
- Allow sellers to propose alternative times.
- Allow both parties to view appointment status.
- Support appointment cancellation.
- Record who cancelled an appointment.
- Store appointment dates and times with timezone awareness.
- Notify both parties about appointment changes.

## FR-15: Notification Management

The system shall support in-app notifications for:

- Seller verification results.
- Property verification results.
- Additional evidence requests.
- Subscription expiry reminders.
- Payment results.
- New inquiries.
- New messages.
- Viewing appointment requests.
- Appointment confirmations.
- Appointment changes.
- Administrative decisions.

Email, SMS, and other external notification providers may be integrated when configured.

A notification delivery failure must not undo a successful payment or verification decision.

## FR-16: Reporting and Moderation

The system shall:

- Allow users to report suspicious properties.
- Allow users to report suspicious accounts.
- Allow authorized administrators to review reports.
- Allow administrators to investigate reported listings.
- Allow administrators to suspend inappropriate listings.
- Allow administrators to manage moderation cases.
- Maintain records of important moderation decisions.

## FR-17: Administrative Dashboard

The system shall provide administrative dashboard areas for:

- Total registered users.
- Buyer and seller statistics.
- Pending seller verifications.
- Pending property verifications.
- Properties requiring additional information.
- Inspections waiting for assignment.
- Inspection reports waiting for review.
- Active and suspended listings.
- Subscription statistics.
- Upcoming subscription expiries.
- Pending and failed payment events.
- User reports.
- Recent audit events.

Dashboard information must respect administrative permissions.

## FR-18: Audit Logging

The system shall record important administrative and business actions, including:

- Seller verification decisions.
- Property verification decisions.
- Property publication and suspension.
- Subscription changes.
- Payment processing events.
- Inspection assignments and decisions.
- User account suspension.
- Moderation actions.

Audit records should include the responsible user, action, relevant record, timestamp, and outcome where applicable.

---

# 5. BUSINESS RULES

These are mandatory rules governing how the marketplace operates.

## BR-01: One Account, Multiple Capabilities

A user may act as both buyer and seller using the same account.

## BR-02: Free Buyer Access

Buyers must not pay to browse properties, save favorites, or contact sellers.

## BR-03: Seller Subscription Revenue

The platform generates its intended revenue through seller subscriptions.

The platform does not collect a percentage commission from property sales.

## BR-04: Independent Verification

Seller verification does not automatically verify the seller's properties.

Each property must have its own verification process.

## BR-05: Payment Does Not Guarantee Publication

A successful subscription payment does not bypass seller verification or property verification.

## BR-06: Configurable Listing Capacity

The maximum number of active published listings depends on the seller's applicable subscription plan.

## BR-07: Publication Eligibility

Only properties satisfying all required verification, subscription, capacity, and listing-status conditions can be publicly published.

## BR-08: Seven-Day Grace Period

Paid subscriptions receive a seven-day grace period after expiry.

Existing eligible listings remain visible during this period, but new publishing is blocked.

## BR-09: Preserve Historical Records

Expired subscriptions, payments, verification decisions, inspection records, and other important history must not be deleted simply because their current status changes.

## BR-10: Direct Negotiation

Buyers and sellers negotiate independently.

The platform does not negotiate or manage the legal transfer.

## BR-11: Inspection Control

Physical inspections are assigned when required by authorized administrators.

An inspector submits findings, but the authorized administrator controls the platform's final property verification decision.

## BR-12: Backend Enforcement

Security, permissions, subscription capacity, payment verification, and publication eligibility must be enforced in the backend.

Frontend checks alone are insufficient.

---

# 6. NON-FUNCTIONAL REQUIREMENTS

Non-functional requirements describe how the system should operate.

## NFR-01: Security

- Passwords must be securely hashed.
- Protected operations must require authentication.
- Role-based authorization must be implemented.
- Resource-level access control must be enforced.
- SQL injection must be prevented using parameterized SQL.
- Private verification documents must be protected.
- Payment callbacks must be validated.
- Secrets must not be committed to GitHub.
- Sensitive information must not be exposed in logs.

## NFR-02: Data Integrity

- Database relationships must use appropriate foreign keys.
- Primary keys must uniquely identify records.
- Required fields must have appropriate constraints.
- Important business operations must use database transactions.
- Duplicate payments must not activate subscriptions twice.
- Listing capacity must be enforced safely.
- Historical business records must be preserved.

## NFR-03: Maintainability

- Follow Object-Oriented Programming principles.
- Use the required architectural layers.
- Separate business logic from presentation.
- Keep SQL operations in repository classes.
- Use meaningful class and method names.
- Organize code into appropriate packages.
- Avoid unnecessary code duplication.
- Document important technical decisions.

## NFR-04: Usability

- Provide clear navigation.
- Use understandable labels and messages.
- Provide useful form validation.
- Display meaningful success and error feedback.
- Provide consistent interface design.
- Make the web application responsive.
- Provide an appropriate desktop interface.

## NFR-05: Performance

- Avoid unnecessary database queries.
- Use appropriate database indexes.
- Support pagination for property listings.
- Optimize property image delivery.
- Avoid loading unnecessary records.
- Keep database operations efficient.

## NFR-06: Reliability

- Handle application errors appropriately.
- Preserve data during failures.
- Use transactions for critical database operations.
- Maintain payment and subscription history.
- Support database backup and restoration.
- Ensure that notification failures do not reverse successful business operations.

## NFR-07: Compatibility

- The desktop application must run on supported Windows environments.
- The web application must work in modern web browsers.
- Both applications must use the same backend and database.
- The web application must support desktop and mobile screen sizes.

## NFR-08: Testability

- Repository operations must be testable.
- Business services must be testable.
- REST APIs must be testable.
- Authentication and authorization must be tested.
- Important business rules must have automated tests.
- Desktop and web integration must be verified.

---

# 7. APPLICATION REQUIREMENTS

The project must contain two integrated applications.

## 7.1 Desktop Application

**Technology:** JavaFX

The desktop application serves all supported user roles (`Guest / Visitor`, `Buyer`, `Seller`, `Inspector`, and `Administrator`) through role-aware desktop workspaces rather than copying a web page layout.

Supported functional areas by role:

- **Public / Guest:** Property browsing, search and filtering, property details, public seller profiles, and static platform information.
- **Buyer:** Dashboard, favorites, inquiries, messaging, viewing appointments, notifications, and profile/security settings.
- **Seller:** Seller onboarding & verification status, property CRUD/submission, image and private document uploads, subscriptions, payments, inquiries, messaging, appointments, and portfolio analytics.
- **Inspector:** Assigned inspections, scheduling, property review, and inspection report/evidence submission.
- **Administrator:** Admin dashboard, user & role management, seller verification, property verification, inspection assignment, subscription plan management, payment monitoring, listing moderation, reports, and audit logs.

The desktop application must communicate exclusively with the shared Spring Boot backend through REST APIs.

It must not contain duplicated business rules or connect directly to MySQL.

## 7.2 Web Application

**Technology:** Spring Boot, Thymeleaf, HTML, CSS and JavaScript.

The web application provides both the public/customer marketplace and authorized internal portals (`Guest`, `Buyer`, `Seller`, `Inspector`, and `Administrator`).

Supported pages and areas:

- **Public:** Home page, property discovery, search and filtering, property details, public seller profiles, and static info pages (`About`, `How It Works`, `Contact`, `FAQ`, `Terms`, `Privacy`).
- **Authentication & Account:** Registration, email verification, login, logout, forgot/reset password, profile & security settings.
- **Buyer & Seller Workspace:** Buyer/Seller dashboards, `"Become a Seller"`, seller verification, subscription plans, payment flow, property management, favorites, inquiries, messaging, viewing appointments, and notifications.
- **Inspector Web Portal (`/inspector/**`):** Assigned inspections, scheduling, and inspection report/evidence submission.
- **Administrator Web Portal (`/admin/**`):** Permission-guarded dashboard, user/role management, seller & property verification queues, inspection management, subscriptions, payments, moderation reports, engagement overview, and audit logs.

The web application must use the same backend business services and database as the desktop application.

---

# 8. MANDATORY TECHNOLOGY REQUIREMENTS

The following stack is required for this university assignment.

| Technology | Responsibility |
|---|---|
| Java 25 | Main programming language |
| JavaFX | Desktop application |
| Spring Boot | Backend and web application |
| HTML | Web page structure |
| CSS | Web styling |
| JavaScript | Web interactivity |
| Thymeleaf | Server-side web presentation |
| MySQL | Relational database |
| JDBC / Spring JdbcTemplate | SQL database access |
| Maven | Dependency and build management |
| Git | Version control |

## 8.1 Architecture Requirements

The application must follow the lecturer's Modified Layered and Clean Architecture.

### Presentation Layer

Responsible for user interaction.

Includes:

- JavaFX desktop presentation.
- Spring Boot web presentation.
- REST API endpoints.

### Business Layer

Responsible for business rules and application operations.

Includes:

- Service classes.
- Request handling and validation.
- Business operations.
- Authorization checks.

### Modified Data Access Layer

Responsible for database communication.

Includes:

- Repository classes.
- JDBC operations.
- Explicit SQL queries.
- Database transactions.

### Domain Layer

Responsible for the main business objects and their relationships.

Examples:

- User.
- Role.
- SellerProfile.
- Property.
- PropertyImage.
- SubscriptionPlan.
- Subscription.
- Payment.
- SellerVerification.
- PropertyVerification.
- Inspection.
- Favorite.
- Inquiry.
- Conversation.
- Message.
- Appointment.
- Notification.
- Report.
- AuditLog.

The detailed class diagram and database relationships will be defined in their respective documentation.

## 8.2 Database Requirements

- Use MySQL as the primary database.
- Use SQL for database creation and operations.
- Use JDBC or Spring JdbcTemplate for database access.
- Define primary keys and foreign keys.
- Use appropriate constraints.
- Implement CRUD operations.
- Use parameterized SQL queries.
- Maintain database integrity.
- Prepare SQL scripts for schema creation and sample data.

## 8.3 Backend Architecture

The backend should initially follow a modular monolith architecture.

This means the backend is one integrated application, but its business functionality is organized into independent modules.

Microservices are not required for this project.

The desktop and web applications must communicate with the same backend.

---

# 9. SYSTEM MODULES

The application will be organized into the following modules:

1. Authentication and Account Management.
2. Seller Profile and Verification.
3. Subscription Management.
4. Payment Management.
5. Property Management.
6. Property Verification and Inspection.
7. Property Search and Discovery.
8. Favorites Management.
9. Inquiry and Messaging.
10. Viewing Appointment Management.
11. Notification Management.
12. Administration, Reporting and Audit.

Each module must have clearly defined responsibilities and must follow the approved architecture.

---

# 10. DATA AND PRIVACY REQUIREMENTS

The system handles personal information, seller identity evidence, property evidence, conversations and payment records.

Therefore:

- Private identity documents must only be accessible to authorized reviewers.
- Public users must not access private seller documents.
- Sellers must not access another seller's private records.
- Buyers must not access another buyer's private information.
- Only conversation participants may access their conversations.
- Payment information must be handled securely.
- Uploaded files must be validated.
- Administrative access must be restricted and audited.
- Sensitive information must not be exposed in application logs.
- Data retention and deletion policies must be defined.

Public property information and private verification information must be stored and accessed separately according to permissions.

---

# 11. DEVELOPMENT PHASES

The complete system will be developed incrementally.

All approved features remain part of the overall system requirements, even if some advanced integrations are implemented in later phases.

## Phase 1: Foundation

- Project setup.
- Database design.
- Authentication.
- User management.
- Role-based authorization.
- Seller profiles.
- Admin permissions.

## Phase 2: Subscription and Payment

- Subscription plan management.
- Free-plan functionality.
- Paid-plan functionality.
- Payment records.
- Payment verification.
- Subscription activation.
- Renewal and expiry.
- Seven-day grace period.

## Phase 3: Property and Verification

- Property CRUD.
- Property images.
- Property evidence.
- Seller verification.
- Property verification.
- Inspection assignment.
- Inspection reports.
- Publication eligibility.

## Phase 4: Marketplace

- Public property browsing.
- Property details.
- Search and filtering.
- Favorites.
- Inquiries.
- Messaging.
- Viewing appointments.
- Notifications.

## Phase 5: Administration and Role-Aware Client Parity

- Web and desktop dashboards across Guest, Buyer, Seller, Inspector, and Admin workspaces.
- User moderation and permission-guarded role assignment.
- Listing moderation, verification, and inspection workflows.
- Reports and analytics.
- Audit logs.
- Payment monitoring.
- Subscription monitoring.

## Phase 6: Integration and Testing

- Desktop-backend integration.
- Web-backend integration.
- Shared database verification.
- Business rule testing.
- Security testing.
- Integration testing.
- User acceptance testing.
- Documentation and presentation preparation.

---

# 12. ACCEPTANCE CRITERIA

The project will be considered functionally successful when the following scenarios can be demonstrated.

## AC-01: Account Management

A user can register, log in, and use the appropriate account capabilities.

## AC-02: Buyer and Seller Integration

One account can perform both buyer and seller activities without requiring separate accounts.

## AC-03: Property Management

An eligible seller can create a property draft, edit it, and submit it for verification.

## AC-04: Seller Verification

An administrator can review seller evidence and approve, reject, or request additional information.

## AC-05: Property Verification

An administrator can review property submissions and make the appropriate verification decision.

## AC-06: Publication Rules

An unverified property cannot become publicly visible simply because it has been created or paid for.

## AC-07: Subscription Management

An administrator can configure subscription plans and their listing limits.

## AC-08: Payment Verification

A paid subscription is activated only after trusted backend payment confirmation. A simulated payment must be clearly identified as a test implementation.

## AC-09: Subscription Expiry

The system applies the seven-day grace period and preserves property records after hiding expired listings.

## AC-10: Property Discovery

A buyer can browse and search eligible published properties.

## AC-11: Buyer-Seller Communication

A buyer can create an inquiry, communicate with a seller, and request a property viewing.

## AC-12: Administration and Multi-Role Access

An administrator can manage verification queues, users/roles, properties, inspections, subscriptions, payments, reports, and audit logs in both the Web Admin Portal and the JavaFX Desktop Application, while Guests, Buyers, Sellers, and Inspectors can access their authorized capabilities in both applications.

## AC-13: Desktop and Web Integration

An operation performed through either the Thymeleaf web application or the JavaFX desktop application must be reflected accurately across the shared backend and database when accessed from the other application, enforcing identical validation, business rules, and permission checks.

## AC-14: SQL Database Operations

The application must demonstrate actual SQL-based database operations through MySQL and JDBC.

## AC-15: Architectural Compliance

The implementation must follow the lecturer's required architecture and maintain separation between presentation, business, data access and domain responsibilities.

---

# 13. UNRESOLVED BUSINESS DECISIONS

The following decisions have not yet been finalized.

The development team and product owner must resolve them before implementing features that depend on them.

| No. | Decision | Status |
|---:|---|---|
| 1 | Final project name and branding | Pending |
| 2 | Launch country and target cities | Pending |
| 3 | Supported languages | Pending |
| 4 | Currency | Pending |
| 5 | Standard and Professional plan prices | Pending |
| 6 | Subscription billing intervals | Pending |
| 7 | Automatic or manual renewal | Pending |
| 8 | Online payment provider | Pending |
| 9 | Seller document requirements | Pending |
| 10 | Property document requirements | Pending |
| 11 | Physical inspection criteria | Pending |
| 12 | Inspection fees, if applicable | Pending |
| 13 | Phone and WhatsApp visibility rules | Pending |
| 14 | Messaging attachment support | Pending |
| 15 | Appointment cancellation policy | Pending |
| 16 | Refund and upgrade policies | Pending |
| 17 | Data retention periods | Pending |
| 18 | Applicable local legal requirements | Pending |

Do not invent final values for these decisions.

Use configurable settings or clearly documented temporary assumptions where implementation must proceed.

---

# 14. DEVELOPMENT RULES FOR AI CODING AGENTS

Any AI coding assistant working on this project must follow these rules.

1. Read this document before implementing features.
2. Read SYSTEM_DESIGN_AND_WORKFLOWS.md to understand the complete business workflows.
3. Follow TECH_STACK.md for all technology decisions.
4. Follow ARCHITECTURE.md for code organization.
5. Follow DATABASE_DESIGN.md for approved database relationships.
6. Follow the lecturer's architecture reference.
7. Do not introduce an alternative programming language or database without approval.
8. Do not replace JavaFX with a web-based desktop application.
9. Do not replace MySQL with another database.
10. Do not duplicate business logic between desktop and web applications.
11. Do not place SQL queries inside presentation controllers.
12. Do not bypass the Service and Repository layers.
13. Do not combine independent business statuses into one field.
14. Do not allow successful payment to bypass seller or property verification.
15. Do not invent unresolved business decisions.
16. Implement one feature at a time.
17. Test each completed feature before proceeding.
18. Update the feature tracker and changelog.
19. Explain important technical decisions.
20. Report incomplete features and known limitations honestly.

Before implementation, the AI agent must identify any contradictions between project documents and request clarification instead of silently changing approved requirements.

---

# 15. DOCUMENT RELATIONSHIPS

This document is the primary functional and non-functional requirements specification.

It must be used together with:

| Document | Responsibility |
|---|---|
| SYSTEM_DESIGN_AND_WORKFLOWS.md | Product concept, business logic and system workflows |
| TECH_STACK.md | Approved technologies and dependencies |
| ARCHITECTURE.md | Required architectural structure |
| DATABASE_DESIGN.md | Database entities and relationships |
| UML_CLASS_DIAGRAM.md | Java class structure |
| docs/UI_UX_GUIDELINES.md | Interface design requirements |
| SECURITY.md | Security and privacy rules |
| API_DOCUMENTATION.md | REST API contracts |
| IMPLEMENTATION_PLAN.md | Development phases and milestones |
| MASTER_PROMPT.md | Instructions for AI-assisted development |

If any document conflicts with this requirements specification or an explicitly approved product decision, the AI agent must identify the conflict and request clarification.

---

# END OF PROJECT REQUIREMENTS