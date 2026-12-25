# ARCHITECTURE.md

# Real Estate Marketplace Management System
## Modified Layered and Clean Architecture

**Document:** `ARCHITECTURE.md`  
**Purpose:** Define the system architecture, layer responsibilities, package organization, communication rules, and dependency boundaries.  
**Architecture Style:** Modified Layered and Clean Architecture  
**Status:** Proposed implementation architecture based on the lecturer's required architecture and the approved project technology stack.

---

# 1. Architecture Overview

The Real Estate Marketplace Management System consists of two role-aware client applications backed by one shared Spring Boot backend:

1. **Desktop Application (`desktop` / `bet-net-desktop`)** — a JavaFX application supporting all roles (**Guest/Visitor, Buyer, Seller, Inspector, and Administrator**) through role-aware desktop workspaces communicating strictly over HTTP REST APIs (`/api/v1/**`).
2. **Web Application (`backend` / `bet-net-backend`)** — a browser-based Thymeleaf marketplace supporting public visitors, Buyers, Sellers, Inspectors (`/inspector/**`), and Administrators (`/admin/**`) using the same backend services and security model.

Both applications use the same Spring Boot backend and MySQL database.

The system follows the lecturer's **Modified Layered and Clean Architecture**, organized into four main layers:

1. Presentation Layer
2. Business / Service Layer
3. Modified Data Access / Repository Layer
4. Domain Layer

The architecture must keep user-interface code, business rules, database operations, and domain models organized and separated.

## 1.1 High-Level System Architecture

```mermaid
flowchart TB
    subgraph CLIENTS["Client Applications"]
        DESKTOP["JavaFX Desktop Application<br/>jsimsdesktop"]
        WEB["Web Application<br/>jsimsweb"]
    end

    subgraph BACKEND["Spring Boot Backend"]
        API["REST API Controllers<br/>Desktop & client /api/v1/**"]
        WEBCTRL["Web Controllers<br/>Thymeleaf"]
        
        subgraph LAYERS["Modified Layered and Clean Architecture"]
            PRESENTATION["1. Presentation Layer"]
            SERVICE["2. Business / Service Layer"]
            REPOSITORY["3. Modified Data Access / Repository Layer"]
            DOMAIN["4. Domain Layer"]
        end

        API --> SERVICE
        WEBCTRL --> SERVICE
        SERVICE --> REPOSITORY
        SERVICE --> DOMAIN
        REPOSITORY --> DOMAIN
    end

    DB[("MySQL Database")]

    DESKTOP -->|"HTTP / REST / JSON"| API
    WEB -->|"HTTP / HTTPS"| WEBCTRL
    REPOSITORY -->|"JDBC / SQL"| DB
```

**Important:** The desktop and web applications must not implement separate copies of the same business rules. Both must use the shared backend services.

---

# 2. Layer Responsibilities

## 2.1 Presentation Layer

**Purpose:** Handle user interaction and display information.

This layer receives user input, displays information, performs basic input validation, and communicates with the appropriate application services.

It must not contain core business rules or direct database operations.

### A. Desktop Presentation

Technology:
- JavaFX
- FXML
- JavaFX CSS

Responsibilities:
- Display desktop screens and dashboards.
- Collect user input.
- Display validation messages.
- Send requests to the backend REST API.
- Display backend responses.
- Handle navigation between screens.

Example screens (role-aware workspaces):
- Guest Marketplace discovery, property details, public seller profile, and info pages.
- Authentication (Sign In, Registration, Forgot/Reset Password) and Account Settings.
- Buyer workspace (Dashboard, Favorites, Inquiries, Messaging, Viewing Appointments, Notifications).
- Seller workspace (Dashboard, Seller Onboarding & Verification, Property CRUD, Subscriptions, Payments).
- Inspector workspace (Assigned Inspections, Scheduling, Report & Evidence Submission).
- Admin workspace (Dashboard, User & Role Management, Seller/Property Verification, Subscriptions, Payments, Moderation Reports, Audit Logs).

Example package:

```text
jsimsdesktop/
└── src/main/java/
    └── com/realestate/desktop/
        ├── controller/
        ├── view/
        ├── service/
        ├── model/
        ├── config/
        └── util/
```

**Desktop controller rule:**

A JavaFX controller must not execute SQL queries or directly access MySQL.

It should call a desktop API client, which communicates with the backend.

### B. Web Presentation

Technology:
- Spring MVC
- Thymeleaf
- HTML
- CSS
- JavaScript

Responsibilities:
- Display marketplace pages.
- Handle browser requests.
- Collect buyer and seller input.
- Display property listings and details.
- Handle web navigation.
- Communicate with backend services through web controllers.

Example pages:
- Public discovery (Home, Property Search, Property Details, Seller Profile, About/How It Works/Contact/FAQ/Terms/Privacy).
- Authentication & Account (Login, Registration, Reset Password, Profile & Security).
- Buyer & Seller workspace (Dashboard, Seller Onboarding, Property Submission, Favorites, Inquiries & Messaging, Appointments, Subscriptions & Payments, Notifications).
- Inspector Web Portal (`/inspector/**`: Assigned Inspections, Scheduling, Report & Evidence Submission).
- Admin Web Portal (`/admin/**`: Permission-guarded Dashboard, Users & Roles, Seller & Property Verification Queues, Inspections, Subscriptions, Payments, Moderation Reports, Engagement, Audit Logs).

Example package:

```text
backend/
└── src/main/java/
    └── com/realestate/
        └── presentation/
            ├── web/
            └── api/
```

The web application uses web controllers to pass requests to the business/service layer.

**Presentation Layer rules:**

- No direct SQL queries.
- No database connections.
- No duplicated business rules.
- No payment approval based only on frontend responses.
- No authorization decisions based only on hidden buttons or frontend restrictions.
- All important operations must be validated and authorized by the backend.

---

## 2.2 Business / Service Layer

**Purpose:** Implement and coordinate the business logic of the system.

This layer is responsible for enforcing the actual rules of the real estate marketplace.

It receives requests from the presentation layer, executes business operations, communicates with repositories, and returns results.

### Responsibilities

- Validate business operations.
- Enforce business rules.
- Coordinate multiple repositories.
- Apply authorization and ownership rules.
- Manage transactions.
- Coordinate verification workflows.
- Manage subscription eligibility.
- Coordinate property publication.
- Process inquiries and appointments.
- Coordinate notifications.
- Record important administrative actions.

### Example services

```text
service/
├── AuthService.java
├── UserService.java
├── SellerService.java
├── SellerVerificationService.java
├── PropertyService.java
├── PropertyVerificationService.java
├── SubscriptionService.java
├── PaymentService.java
├── InquiryService.java
├── MessageService.java
├── AppointmentService.java
├── InspectionService.java
├── NotificationService.java
├── FavoriteService.java
├── ReportService.java
└── AuditLogService.java
```

### Example: Property Publication

When a seller wants to publish a property, the service layer must check:

1. Is the user authenticated?
2. Is the user authorized to manage this property?
3. Is the seller verification approved?
4. Is the property verification approved?
5. Is the subscription eligible?
6. Is the subscription within its allowed period?
7. Is the seller within the active listing limit?
8. Does the property satisfy all publication requirements?

Only when all required conditions are satisfied should the system allow publication.

The frontend must not decide that a property is eligible by itself.

### Example Service Flow

```java
public class PropertyService {

    private final PropertyRepository propertyRepository;
    private final SellerVerificationService sellerVerificationService;
    private final PropertyVerificationService propertyVerificationService;
    private final SubscriptionService subscriptionService;

    public void publishProperty(Long propertyId, Long sellerId) {

        // 1. Verify seller eligibility.
        // 2. Verify property approval.
        // 3. Check subscription eligibility.
        // 4. Check listing capacity.
        // 5. Publish the property.
    }
}
```

This is an illustrative structure. The actual implementation must use the project's dependency-injection and transaction configuration.

**Business / Service Layer rules:**

- Business rules belong here, not in JavaFX controllers or web controllers.
- Services should coordinate repository operations.
- Services must not contain UI-specific code.
- Services must not directly expose database implementation details.
- Important multi-step operations must use appropriate database transactions.
- Security-sensitive decisions must be enforced on the backend.

---

## 2.3 Modified Data Access / Repository Layer

**Purpose:** Manage communication between the application and the MySQL database.

This layer is responsible for database operations using JDBC and SQL.

It receives requests from the service layer, executes database operations, and returns the required data.

### Responsibilities

- Execute SQL queries.
- Insert records.
- Update records.
- Delete records where appropriate.
- Retrieve records.
- Map database results into domain objects.
- Handle database access exceptions.
- Support transaction-aware data operations.

### Technology

- JDBC
- Spring JdbcTemplate
- MySQL Connector/J
- MySQL

### Example repositories

```text
repository/
├── UserRepository.java
├── SellerRepository.java
├── PropertyRepository.java
├── SellerVerificationRepository.java
├── PropertyVerificationRepository.java
├── SubscriptionRepository.java
├── PaymentRepository.java
├── InquiryRepository.java
├── MessageRepository.java
├── AppointmentRepository.java
├── InspectionRepository.java
├── FavoriteRepository.java
├── ReportRepository.java
└── AuditLogRepository.java
```

### Example Repository

```java
@Repository
public class PropertyRepository {

    private final JdbcTemplate jdbcTemplate;

    public PropertyRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Property> findAllAvailable() {

        String sql = """
            SELECT *
            FROM properties
            WHERE listing_status = ?
            """;

        return jdbcTemplate.query(
            sql,
            new BeanPropertyRowMapper<>(Property.class),
            "PUBLISHED"
        );
    }
}
```

This is an illustrative example. Actual queries must use the final database schema and appropriate result mapping.

**Repository Layer rules:**

- SQL queries belong in repository implementations.
- Repositories must not contain business decisions.
- Repositories must not depend on JavaFX or web controllers.
- Repositories must not decide whether a user is allowed to publish a property.
- Use parameterized SQL rather than unsafe string concatenation.
- Use transaction management for operations that require atomicity.

### Why is this called Modified Data Access?

The repository layer is responsible for data access, but the project also uses a separate Domain Layer.

Repositories work with domain objects rather than making database-specific structures the central representation of the business.

This keeps database implementation details separate from the application's business concepts.

---

## 2.4 Domain Layer

**Purpose:** Represent the main concepts, entities, and business objects of the real estate marketplace.

The Domain Layer defines the objects that represent the system's important concepts.

Examples include:

- User
- Seller
- Property
- Subscription
- Payment
- Inquiry
- Message
- Appointment
- Inspection
- Favorite
- Report

### Example Domain Structure

```text
domain/
├── entity/
│   ├── User.java
│   ├── Seller.java
│   ├── Property.java
│   ├── Subscription.java
│   ├── SubscriptionPlan.java
│   ├── Payment.java
│   ├── Inquiry.java
│   ├── Message.java
│   ├── Appointment.java
│   ├── Inspection.java
│   ├── Favorite.java
│   ├── Report.java
│   └── AuditLog.java
│
├── enums/
│   ├── UserRole.java
│   ├── SellerType.java
│   ├── PropertyStatus.java
│   ├── VerificationStatus.java
│   ├── SubscriptionStatus.java
│   └── PaymentStatus.java
│
└── valueobject/
    ├── Money.java
    └── PropertyLocation.java
```

### Example Domain Entity

```java
public class Property {

    private Long id;
    private String title;
    private String description;
    private String propertyType;
    private double price;
    private String currency;
    private String listingStatus;

    // Constructors, getters and setters
}
```

This is only an example. The final entity must reflect the actual database design and business requirements.

**Domain Layer rules:**

- Represent real marketplace concepts.
- Avoid JavaFX-specific dependencies.
- Avoid web-framework-specific dependencies.
- Avoid direct JDBC operations.
- Avoid database connection management.
- Do not put presentation logic inside domain entities.
- Keep the domain independent of infrastructure details as much as practical.

The Domain Layer is used by the service and repository layers to represent application data and business concepts.

---

# 3. Communication Between Layers

The following communication rules must be followed.

## 3.1 Main Backend Flow

```mermaid
flowchart TD
    A["User Action"] --> B["Presentation Layer"]
    B --> C["Business / Service Layer"]
    C --> D["Domain Objects"]
    C --> E["Repository Layer"]
    E --> F[("MySQL Database")]
    F --> E
    E --> C
    C --> B
    B --> G["Display Result"]
```

Example: A seller creates a property.

1. Seller fills in the property form.
2. Presentation Layer receives the input.
3. Property Controller calls PropertyService.
4. PropertyService validates the request.
5. PropertyService uses PropertyRepository.
6. PropertyRepository executes SQL using JDBC.
7. MySQL stores the property.
8. Repository returns the result.
9. Service returns the operation result.
10. Presentation Layer displays the result.

## 3.2 Allowed Communication

| Component | Can communicate with |
|---|---|
| JavaFX Controller | Desktop API Client |
| Desktop API Client | Backend REST API |
| Web Controller | Business / Service Layer |
| REST API Controller | Business / Service Layer |
| Business / Service Layer | Repository Layer and Domain Layer |
| Repository Layer | MySQL and Domain Objects |
| Domain Layer | Should not depend on presentation or infrastructure |

**Important:** Do not bypass the service layer to access repositories directly from controllers.

---

# 4. Desktop and Web Application Integration

The desktop and web applications are separate clients of the same backend.

They must not create separate databases or separate implementations of marketplace business rules.

## 4.1 Desktop Application Communication

The JavaFX desktop application communicates with the Spring Boot backend through HTTP REST APIs.

Example:

```text
JavaFX Controller
       |
       v
Desktop API Client
       |
       | HTTP Request / JSON
       v
Spring Boot REST Controller
       |
       v
Business / Service Layer
       |
       v
Repository Layer
       |
       v
MySQL
```

Example endpoint:

```http
GET /api/admin/properties/pending
```

The desktop application receives the backend response and displays the pending properties.

## 4.2 Web Application Communication

The web application uses Spring MVC controllers and Thymeleaf.

Example:

```text
Browser
   |
   v
Spring MVC Web Controller
   |
   v
Business / Service Layer
   |
   v
Repository Layer
   |
   v
MySQL
```

The web application must use the same services and business rules as the desktop application.

## 4.3 Shared Backend Principle

Both applications share:

- Registration (`Buyer`, `Seller`, or `Buyer + Seller`), email verification, authentication, and authorization rules.
- User profile management and `"Become a Seller"` role addition on a single account.
- Property management.
- Configurable seller verification with decision history.
- Property verification.
- Subscription management.
- Payment processing.
- Inquiry and messaging operations.
- Appointment management.
- Inspection management.
- Notifications.
- Audit logging.
- Database access.

The two interfaces may have different layouts and workflows, but their underlying business rules must remain consistent.

---

# 5. Recommended Backend Package Structure

Use a feature-organized package structure while preserving the four required architecture layers.

```text
backend/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/realestate/
│   │   │
│   │   │       ├── presentation/
│   │   │       │   ├── web/
│   │   │       │   ├── api/
│   │   │       │   └── dto/
│   │   │       │
│   │   │       ├── service/
│   │   │       │   ├── auth/
│   │   │       │   ├── user/
│   │   │       │   ├── seller/
│   │   │       │   ├── property/
│   │   │       │   ├── verification/
│   │   │       │   ├── subscription/
│   │   │       │   ├── payment/
│   │   │       │   ├── inquiry/
│   │   │       │   ├── messaging/
│   │   │       │   ├── appointment/
│   │   │       │   ├── inspection/
│   │   │       │   ├── notification/
│   │   │       │   └── administration/
│   │   │       │
│   │   │       ├── repository/
│   │   │       │   ├── user/
│   │   │       │   ├── seller/
│   │   │       │   ├── property/
│   │   │       │   ├── subscription/
│   │   │       │   ├── payment/
│   │   │       │   └── communication/
│   │   │       │
│   │   │       ├── domain/
│   │   │       │   ├── entity/
│   │   │       │   ├── enums/
│   │   │       │   └── valueobject/
│   │   │       │
│   │   │       ├── config/
│   │   │       ├── security/
│   │   │       ├── exception/
│   │   │       └── RealEstateApplication.java
│   │   │
│   │   └── resources/
│   │       ├── templates/
│   │       ├── static/
│   │       │   ├── css/
│   │       │   ├── js/
│   │       │   └── images/
│   │       ├── db/
│   │       │   └── migration/
│   │       └── application.properties
│   │
│   └── test/
│       └── java/
│
└── pom.xml
```

The structure may be adjusted as the project grows, but the four architecture layers must remain clearly identifiable.

---

# 6. Recommended Desktop Package Structure

```text
jsimsdesktop/
│
├── src/main/
│   ├── java/com/realestate/desktop/
│   │   ├── controller/
│   │   ├── view/
│   │   ├── service/
│   │   │   └── api/
│   │   ├── model/
│   │   ├── config/
│   │   ├── util/
│   │   └── DesktopApplication.java
│   │
│   └── resources/
│       ├── fxml/
│       ├── css/
│       ├── images/
│       └── config/
│
└── pom.xml
```

The desktop `service/api` package contains API clients for communicating with the Spring Boot backend. It is not a second implementation of the backend business/service layer.

The desktop application may have lightweight client-side models for API responses, but the backend remains the authoritative source of business data and rules.

---

# 7. Important Business Rules and Their Architectural Location

The following table identifies where important operations must be implemented.

| Operation | Responsible layer |
|---|---|
| Login form display | Presentation |
| Password verification | Backend security / service |
| User registration | User Service |
| Seller verification | Seller Verification Service |
| Property creation | Property Service |
| Property approval | Property Verification Service |
| Subscription eligibility | Subscription Service |
| Payment confirmation | Payment Service |
| Listing capacity validation | Property / Subscription Services |
| Property publication | Property Service |
| Saving favorites | Favorite Service |
| Sending messages | Messaging Service |
| Booking viewings | Appointment Service |
| Inspection assignment | Inspection Service |
| SQL queries | Repository Layer |
| Database entity representation | Domain Layer |

A rule must have one authoritative backend implementation, even if several screens use it.

---

# 8. Security and Access Control

Security must be enforced by the backend, not just by the user interface.

## 8.1 Authentication

- Use Spring Security.
- Securely hash passwords.
- Protect authenticated endpoints.
- Use secure session handling.
- Apply appropriate authentication to both clients.

## 8.2 Authorization

The backend must check user roles and resource ownership.

Examples:

- Buyers can access their own favorites and inquiries.
- Sellers can manage only properties they are authorized to manage.
- Inspectors can access their assigned inspections.
- Verification administrators can review authorized verification records.
- Finance administrators can access permitted payment and subscription operations.
- Sensitive administrative actions must be audited.

## 8.3 Private Documents

Identity documents, ownership evidence, and other private verification files must not be exposed through public static URLs.

Access must be checked by the backend.

## 8.4 Payment Security

- Do not trust frontend payment success messages.
- Verify payment using the trusted backend/payment-provider mechanism.
- Process payment events safely and idempotently.
- Do not activate a paid subscription based only on a browser redirect.
- Payment must not automatically approve a seller or property.

---

# 9. Transaction and Data Consistency Rules

Some operations require multiple database changes to succeed or fail together.

Use appropriate Spring transaction management.

Examples:

### Property Publication

The system must safely check listing capacity and publish the property without allowing concurrent requests to exceed the seller's plan limit.

### Payment Confirmation

Payment verification and subscription activation must be processed consistently.

### Verification Decision

The system should save the decision, reviewer, timestamp, reason, and related status changes consistently.

### Messaging

Saving a message and updating relevant conversation information should be handled consistently.

The service layer should coordinate these operations, with repositories performing the required database operations.

---

# 10. Architecture Testing Requirements

Testing should verify both individual layers and the communication between them.

| Test type | What to test |
|---|---|
| Unit tests | Service business rules |
| Repository tests | SQL operations and database mapping |
| Controller tests | Request handling and responses |
| API integration tests | Desktop API communication |
| Security tests | Authentication and authorization |
| Transaction tests | Atomic multi-step operations |
| End-to-end tests | Complete buyer, seller, and admin workflows |

Use JUnit 5, Mockito, and Spring Boot Test as appropriate.

---

# 11. Architecture Rules for AI Development Agents

Any AI coding agent working on this project must follow these rules.

1. Read `PROJECT_REQUIREMENTS.md`, `TECH_STACK.md`, `SYSTEM_DESIGN_AND_WORKFLOWS.md`, and this document before implementation.
2. Preserve the lecturer's Modified Layered and Clean Architecture.
3. Keep the four architecture layers identifiable.
4. Do not put SQL queries inside controllers or services.
5. Do not put business rules inside JavaFX controllers or web controllers.
6. Do not connect the JavaFX desktop application directly to MySQL.
7. Both applications must use the same backend business logic.
8. Use REST APIs for communication between the desktop application and backend.
9. Use Spring MVC controllers for the Thymeleaf web application.
10. Keep domain objects independent of JavaFX and web presentation frameworks.
11. Use JDBC / Spring JdbcTemplate for database access.
12. Do not introduce an ORM as the primary database-access approach without approval.
13. Apply authentication, authorization, validation, and transaction management on the backend.
14. Do not duplicate business logic between desktop and web applications.
15. Implement features incrementally according to the project's development phases.
16. Do not create all modules at once.
17. Do not restructure the entire project without explaining the reason and receiving approval.
18. Add tests for important business rules.
19. Document any architecture deviation and explain why it is necessary.
20. Do not silently change confirmed business decisions.

---

# 12. Development Principle

The system must be implemented incrementally.

Recommended implementation order:

1. Project foundation and architecture setup.
2. Database configuration and migrations.
3. Domain entities and repository foundation.
4. Authentication and user management.
5. Seller profiles and seller verification.
6. Subscription plans and payment management.
7. Property management and property verification.
8. Buyer marketplace features.
9. Inquiries, messaging, and appointments.
10. Inspection management.
11. Role-aware Desktop and Web administration & customer parity.
12. Reporting, auditing, testing, and deployment.

The exact implementation order can be adjusted when dependencies require it, but no major feature should bypass the architecture.

---

# 13. Final Architecture Principle

The most important rule of this project is:

**Two applications, one backend, one database, and one authoritative set of business rules.**

- JavaFX provides the desktop interface.
- Thymeleaf provides the web interface.
- Spring Boot provides the shared backend.
- The Business / Service Layer controls business operations.
- The Modified Data Access / Repository Layer handles SQL and database communication.
- The Domain Layer represents the system's core business concepts.
- MySQL stores the system's persistent data.

Every feature must respect these boundaries so that the project remains organized, testable, maintainable, and consistent with the lecturer's required architecture.

---

# 14. Development-Only Demo Portfolio Seeding

- `com.realestate.config.DemoSeedRunner` is guarded by `@Profile("dev")` and `@ConditionalOnProperty(prefix = "app.demo-seed", name = "enabled", havingValue = "true")` (configured in `application-dev.properties`) so it never runs in default or production profiles.
- Passwords are never stored in source files, SQL, properties, or logs: `app.demo-seed.seller-password` binds exclusively from `BETNET_DEMO_SELLER_PASSWORD`, skipping cleanly when unset.
- The runner registers one demo seller (`seller12@gmail.com`, `SellerType.COMPANY`) through `AuthService`, verifies email via the dev preview flow, uploads required verification documents (`NATIONAL_ID`, `BUSINESS_REGISTRATION`) and submits `SellerService.submitVerificationApplication`, then idempotently creates 18 researched Ethiopian property listings with open-license images stored via `PrivateFileStorageService`. When an active `ADMIN` account exists (`resolveReviewerAdminId`), Option B executes the legitimate `SellerService.decideVerification(APPROVED)`, `PaymentService` (`SANDBOX_TEST` activation of a `>= 10`-listing subscription plan), `PropertyVerificationService.decide(...)`, and `PropertyService.changeListingStatusBySeller(PUBLISHED)` transitions resulting in `10` published, `4` pending review, `3` drafts, and `1` rejected listing — without bypassing any business rule or audit log.
- All 18 unique sample property photographs and their source attributions are recorded in `backend/src/main/resources/demo-media/ATTRIBUTION.md`.

**End of document.**