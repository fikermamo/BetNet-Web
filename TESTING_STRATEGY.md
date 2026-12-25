# TESTING_STRATEGY.md

# Real Estate Marketplace Management System — Testing Strategy

**Project:** Real Estate Marketplace Management System  
**Document:** Testing Strategy and Quality Assurance Guidelines  
**Backend:** Java 25 + Spring Boot  
**Desktop:** JavaFX + FXML  
**Web:** Spring MVC + Thymeleaf  
**Database:** MySQL  
**Testing Framework:** JUnit 5, Mockito, Spring Boot Test

---

## 1. Purpose

This document defines how the Real Estate Marketplace Management System must be tested throughout development.

The system contains two client applications sharing one backend and database. Testing must verify that all three parts work together correctly:

1. JavaFX desktop application.
2. Thymeleaf web application.
3. Spring Boot backend and MySQL database.

Testing must cover functionality, business rules, security, database integrity, user experience, and application reliability.

**A feature is not complete just because its interface works. Its business logic, backend operations, database behavior, permissions, and error handling must also work correctly.**

## 2. Testing Objectives

The testing process must ensure that:

- Features meet the requirements in `PROJECT_REQUIREMENTS.md`.
- Both applications communicate correctly with the shared backend.
- Business rules are enforced by the backend.
- Database operations produce correct and consistent results.
- Unauthorized users cannot access restricted operations.
- Payment and subscription workflows behave correctly.
- Private documents remain protected.
- Errors are handled safely.
- Existing functionality does not break when new features are introduced.
- The system is stable enough for demonstration and deployment.

## 3. Testing Technology Stack

Use the following tools where appropriate.

| Tool | Purpose |
|---|---|
| JUnit 5 | Unit and automated tests |
| Mockito | Mocking dependencies |
| Spring Boot Test | Spring application testing |
| MockMvc | Testing Spring MVC controllers and endpoints |
| MySQL | Database integration testing |
| Testcontainers | Isolated MySQL testing when Docker is available |
| JavaFX TestFX | JavaFX interface testing where needed |
| Postman | Manual API testing |
| Browser developer tools | Web interface and network testing |
| Maven | Running and managing tests |

### Important technology rules

- Use JUnit 5 as the primary testing framework.
- Use Mockito to isolate units under test.
- Use Spring Boot Test for backend integration tests.
- Use MockMvc for controller and security testing.
- Test JDBC operations against MySQL where database-specific behavior matters.
- Do not replace the production MySQL database with an incompatible database for all integration tests.
- Testcontainers may be used if the development environment supports Docker.
- If Docker is unavailable, use a separate test MySQL database.
- JavaFX TestFX is optional; do not introduce unnecessary dependencies just to test simple interface elements.

## 4. Testing Levels

The project must use multiple levels of testing.

### 4.1 Unit Testing

Unit tests verify individual classes and methods independently.

Examples:

- Password validation.
- Subscription eligibility calculation.
- Listing-limit calculation.
- Property publication rules.
- Payment status validation.
- Property search filter validation.
- User permission checks.

Unit tests should be fast and should not require a real database or external payment provider.

Use Mockito when a class depends on another service or repository.

### 4.2 Integration Testing

Integration tests verify that multiple components work together.

Examples:

- Service communicating with JDBC repository.
- Spring Security protecting endpoints.
- Backend saving a property in MySQL.
- Seller verification updating account eligibility.
- Payment confirmation activating a subscription.
- Property publication checking subscription limits.

Integration tests should use the actual application configuration and a dedicated test database.

### 4.3 API Testing

API tests verify communication between clients and the backend.

Test:

- HTTP methods.
- Request validation.
- Response structure.
- Status codes.
- Authentication.
- Authorization.
- Pagination and filtering.
- File uploads and downloads.
- Error responses.

Use MockMvc for automated controller tests and Postman for manual API exploration.

### 4.4 User Interface Testing

UI tests verify that the user can interact with the applications correctly.

**JavaFX desktop application:**

- Screens open correctly.
- Navigation works.
- Forms accept valid input.
- Invalid input produces useful messages.
- Tables display backend data.
- Loading and error states are handled.
- Users cannot perform unauthorized operations.

**Thymeleaf web application:**

- Pages render correctly.
- Navigation links work.
- Forms submit correctly.
- Search and filtering work.
- Responsive layouts work on different screen sizes.
- Authentication and logout work.
- Validation messages appear correctly.

### 4.5 End-to-End Testing

End-to-end tests verify complete workflows across the system.

For example:

1. A seller registers.
2. The seller submits verification information.
3. An administrator reviews the application.
4. The seller creates a property.
5. The property is submitted for verification.
6. The property is approved.
7. The seller meets subscription requirements.
8. The property becomes eligible for publication.
9. A buyer finds the property.
10. The buyer sends an inquiry.
11. The seller receives and responds to the inquiry.

The test must verify the resulting database state and user-visible behavior.

## 5. Testing Architecture

The tests should be organized according to the actual project modules.

Suggested Maven structure:

```text
real-estate-marketplace/
│
├── backend/
│   └── src/
│       ├── main/
│       │   └── java/
│       │
│       └── test/
│           ├── java/
│           │   └── .../
│           │       ├── domain/
│           │       ├── service/
│           │       ├── repository/
│           │       ├── controller/
│           │       ├── security/
│           │       └── integration/
│           │
│           └── resources/
│               ├── application-test.yml
│               └── test-data/
│
├── desktop-app/
│   └── src/
│       └── test/
│           └── java/
│
├── web-app/
│   └── src/
│       └── test/
│           └── java/
│
└── pom.xml
```

Adapt this structure to the actual Maven module arrangement defined in `ARCHITECTURE.md`.

Do not create duplicate test folders or unnecessary modules if the project already has an established structure.

## 6. Testing Requirements by Module

### 6.1 Authentication and User Management

Test cases:

| Test | Expected result |
|---|---|
| Register with valid information | Account created |
| Register with an existing email | Request rejected |
| Register with invalid email | Validation error |
| Register with weak password | Validation error |
| Login with correct credentials | Authentication succeeds |
| Login with incorrect credentials | Authentication fails safely |
| Logout | Session invalidated |
| Access protected endpoint without authentication | Request rejected |
| Reset password with expired token | Request rejected |

Also verify that passwords are hashed and never returned in API responses.

### 6.2 Seller Verification

Test cases:

- Seller submits valid verification information.
- Seller submits incomplete information.
- Seller uploads an invalid document.
- Seller attempts to access another seller's documents.
- Administrator approves verification.
- Administrator rejects verification with a reason.
- Seller attempts to approve their own verification.

Expected result: only authorized administrators can approve or reject seller verification.

### 6.3 Subscription Management

Test cases:

- Seller receives the correct free-plan listing limit.
- Seller purchases an eligible subscription.
- Subscription activation follows verified payment.
- Expired subscription enters the configured grace period.
- Existing eligible listings remain visible during grace.
- New publishing is blocked when required.
- Paid-plan listings are hidden after grace expires.
- Renewal re-evaluates eligibility.
- Duplicate payment events do not activate duplicate subscriptions.

Test date and time behavior carefully. Use a controllable clock in business logic rather than relying on the real current time in unit tests.

### 6.4 Property Management

Test cases:

- Seller creates a property.
- Seller edits their own property.
- Seller attempts to edit another seller's property.
- Seller submits incomplete property information.
- Seller uploads valid property images.
- Seller uploads an invalid file.
- Seller submits a property for verification.
- Administrator approves or rejects a property.
- Property is published only when all publication requirements are met.
- Hidden or rejected properties do not appear in public search.

### 6.5 Property Search and Discovery

Test:

- Search by location.
- Search by property type.
- Search by price range.
- Search by number of bedrooms.
- Combine multiple filters.
- Sort results.
- Paginate results.
- Search with no matching properties.
- Submit invalid filter values.

Verify that public search returns only properties eligible for public display.

### 6.6 Favorites

Test:

- Buyer adds a property to favorites.
- Buyer removes a favorite.
- Buyer views their favorites.
- Duplicate favorite requests are handled correctly.
- Buyer cannot access another user's private favorites.
- Invalid property IDs are rejected.

### 6.7 Inquiries and Messaging

Test:

- Buyer sends an inquiry.
- Seller receives the inquiry.
- Unauthorized users cannot read private conversations.
- Only conversation participants can send messages.
- Invalid or empty messages are rejected.
- Message history is returned in the correct order.
- Relevant notifications are created.

### 6.8 Appointments and Inspections

Test:

- Authorized users create appointments.
- Invalid appointment dates are rejected.
- Conflicting appointments are handled according to the business rules.
- Only authorized users can update appointment status.
- Inspectors can access only assigned inspections.
- Inspection results are recorded correctly.
- Unauthorized users cannot change inspection results.

### 6.9 Administration

Test:

- Administrator accesses authorized management screens.
- Users without administrative permissions are rejected.
- Administrator approves or rejects seller verification.
- Administrator approves or rejects property verification.
- Administrative actions are recorded in audit logs.
- An administrator cannot perform actions beyond their assigned permissions.

## 7. Database Testing

Database tests must verify the integrity of MySQL data.

Test:

- Successful insertion.
- Successful updates.
- Correct deletion or soft-deletion behavior.
- Foreign-key constraints.
- Unique constraints.
- Required fields.
- Transaction rollback.
- Concurrent updates where relevant.
- Correct pagination and filtering.
- Correct date and monetary values.
- Database migration execution.

### Transaction testing

Sensitive workflows must be tested for transaction consistency.

Example: payment confirmation and subscription activation.

If an operation fails partway through, the system must not leave inconsistent data.

Test rollback behavior explicitly.

### Test database rules

- Never use the production database for automated tests.
- Use a dedicated test database or isolated Testcontainers instance.
- Reset test data between tests where necessary.
- Use migrations to prepare the test schema.
- Do not rely on the order in which tests execute.
- Never use real user documents or production payment credentials.

## 8. Security Testing

Security tests must follow `SECURITY.md`.

At minimum, test:

| Security area | Expected behavior |
|---|---|
| Password storage | Passwords are hashed |
| Authentication | Invalid credentials are rejected |
| Authorization | Unauthorized operations are blocked |
| Resource ownership | Users cannot access another user's private records |
| SQL injection | User input cannot alter SQL query structure |
| CSRF | Protected browser requests require valid CSRF protection |
| XSS | Untrusted content is safely rendered |
| File uploads | Invalid and oversized files are rejected |
| Private downloads | Unauthorized downloads are blocked |
| Payment verification | Untrusted payment confirmations are rejected |
| Rate limiting | Excessive requests are controlled |
| Error handling | Sensitive internal details are not exposed |

Security testing must be repeated when authentication, file storage, payments, or authorization rules change.

## 9. API Testing

Every API endpoint must be tested for:

- Valid requests.
- Invalid requests.
- Missing required fields.
- Incorrect data types.
- Unauthenticated requests.
- Unauthorized requests.
- Missing resources.
- Unexpected server errors.
- Correct response status.
- Correct response structure.

### Example API test scenarios

| Endpoint | Scenario | Expected result |
|---|---|---|
| POST `/api/v1/auth/register` | Valid registration | Account created |
| POST `/api/v1/auth/login` | Incorrect password | Authentication rejected |
| GET `/api/v1/properties` | Public search | Eligible properties returned |
| POST `/api/v1/properties` | Unauthenticated request | Rejected |
| PUT `/api/v1/properties/{id}` | Seller edits another seller's property | Forbidden |
| POST `/api/v1/favorites` | Buyer adds favorite | Favorite created |
| POST `/api/v1/payments` | Invalid payment information | Rejected |
| GET `/api/v1/admin/...` | Non-admin request | Forbidden |

The endpoint names and response formats must remain aligned with `API_DESIGN.md`.

## 10. Desktop Application Testing

The JavaFX application must be tested as an independent client of the backend.

Test:

- Application starts successfully.
- Login works.
- Logout works.
- Navigation between screens works.
- Forms validate input.
- Tables display correct information.
- Search and filtering work.
- Backend errors are displayed safely.
- Network failures are handled.
- Loading indicators appear during long operations.
- Unauthorized operations are rejected by the backend.
- Application does not expose database credentials.

Do not duplicate backend business logic inside JavaFX controllers.

JavaFX should display results and collect input. The backend remains responsible for business decisions.

## 11. Web Application Testing

The Thymeleaf application must be tested in a browser.

Test:

- Home page loads.
- Registration and login work.
- Public property browsing works.
- Search and filters work.
- Property details display correctly.
- Favorites work.
- Inquiry forms work.
- Seller dashboard works.
- Administrative pages require proper permissions.
- Validation errors are displayed correctly.
- Logout works.
- Pages remain usable on desktop, tablet, and mobile screen sizes.

Check browser console errors and failed network requests during testing.

## 12. Cross-Application Consistency Testing

Both applications share the same backend and database.

Tests must verify that changes made in one application are correctly reflected in the other.

Examples:

1. An administrator approves a seller using the desktop application.
2. The seller's updated status is reflected in the web application.

Another example:

1. A seller creates a property through the web application.
2. An authorized administrator views the property in the desktop application.
3. The administrator approves the property.
4. The property status is updated in the web application.

The applications must not maintain separate conflicting versions of important business data.

## 13. Test Data Management

Create controlled test accounts and sample records.

Suggested test accounts:

| Account | Role | Purpose |
|---|---|---|
| Buyer A | Buyer | Browse and inquire |
| Seller A | Seller | Create and manage properties |
| Seller B | Seller | Test ownership restrictions |
| Inspector A | Inspector | Test inspection permissions |
| Admin A | Administrator | Test management operations |

Use fake names, email addresses, phone numbers, properties, and documents.

Test data must be clearly separated from real data.

Never use real identity documents or payment credentials in ordinary development tests.

## 14. Test Naming and Organization

Use descriptive test names.

Example:

```java
@Test
void shouldRejectPropertyUpdateWhenSellerDoesNotOwnProperty() {
    // Arrange
    // Act
    // Assert
}
```

Another example:

```java
@Test
void shouldPreventPropertyPublicationWhenSubscriptionLimitIsReached() {
    // Arrange
    // Act
    // Assert
}
```

Use the Arrange-Act-Assert pattern:

1. Arrange: Prepare the required data.
2. Act: Execute the operation.
3. Assert: Verify the expected result.

Test methods should focus on one behavior at a time.

## 15. Running Tests with Maven

Run tests from the project root when the Maven structure supports it.

Run all tests:

```bash
mvn test
```

Run tests and package the application:

```bash
mvn verify
```

Run tests for a specific module:

```bash
mvn -pl backend test
```

Run a specific test class:

```bash
mvn -pl backend -Dtest=PropertyServiceTest test
```

These commands must be adjusted to the actual module names and Maven configuration.

Do not skip failing tests just to obtain a successful build.

## 16. Continuous Testing and Git Workflow

Testing must be part of the feature-by-feature development process.

For each feature:

1. Review the feature requirements.
2. Implement the feature.
3. Write unit tests.
4. Write integration tests where necessary.
5. Test relevant API endpoints.
6. Test the user interface.
7. Run existing regression tests.
8. Fix failures.
9. Review security requirements.
10. Commit the completed feature.

### Before every feature commit

Run:

```bash
mvn test
```

For important integration or release checkpoints, run:

```bash
mvn verify
```

A feature must not be committed as complete while its relevant tests are failing.

Do not commit the entire project at once. Follow the project's feature-by-feature Git workflow.

## 17. Definition of Done

A feature is considered complete only when:

- Its requirements have been implemented.
- Its business logic works correctly.
- Its backend endpoints work correctly.
- Database operations are verified.
- Authentication and authorization are tested.
- Input validation works.
- Error handling works.
- Relevant UI behavior has been tested.
- Automated tests pass.
- Existing features still work.
- No sensitive information is exposed.
- Documentation is updated where necessary.

## 18. Final System Acceptance Testing

Before the final university demonstration, perform complete acceptance testing.

### Main acceptance scenarios

**Scenario 1: Buyer workflow**

- Open the marketplace.
- Browse properties.
- Search and filter properties.
- View property details.
- Add a property to favorites.
- Send an inquiry.
- View relevant responses.

**Scenario 2: Seller workflow**

- Register.
- Complete seller information.
- Submit verification documents.
- Create a property.
- Upload property images and documents.
- Submit the property for verification.
- Complete subscription payment where applicable.
- Publish the property when eligible.
- Manage inquiries.

**Scenario 3: Administrator workflow**

- Log in to the desktop application.
- View pending seller verifications.
- Approve or reject a seller.
- Review property submissions.
- Approve or reject a property.
- Manage users and subscriptions according to permissions.
- Review reports and audit records.

**Scenario 4: Inspector workflow**

- View assigned inspections.
- Review relevant property information.
- Record inspection results.
- Submit the inspection report.
- Verify that unauthorized inspection access is blocked.

**Scenario 5: Cross-application workflow**

- Make a change through one application.
- Verify that the other application reflects the change.
- Confirm that both applications use the same backend and database.

## 19. Instructions for Antigravity

Before writing implementation code:

1. Read all existing project documentation.
2. Inspect the actual project structure.
3. Identify the existing Maven modules.
4. Follow the architecture already documented.
5. Create tests alongside each feature.
6. Do not postpone all testing until the end.
7. Use MySQL-compatible integration tests.
8. Do not replace JDBC with an ORM.
9. Do not introduce unnecessary testing frameworks.
10. Do not silently skip failing tests.
11. Report test results accurately.
12. Fix failures before declaring a feature complete.
13. Keep tests organized and maintainable.
14. Preserve existing working tests when adding new functionality.
15. Update this document when an important testing decision changes.

## 20. Final Testing Principle

**Every feature must be tested at the level where its behavior actually occurs.**

- Business rules require unit tests.
- Database operations require integration tests.
- API behavior requires endpoint tests.
- User interaction requires UI tests.
- Complete workflows require end-to-end tests.
- Access restrictions require security tests.

The objective is not simply to produce a project that runs. The objective is to produce a reliable, secure, functional, and demonstrable Real Estate Marketplace Management System.