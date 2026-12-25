# SECURITY.md

# Real Estate Marketplace Management System — Security Standards

**Project:** Real Estate Marketplace Management System  
**Document:** Security Requirements and Implementation Guidelines  
**Backend:** Java 25 + Spring Boot + Spring Security  
**Database:** MySQL  
**Applications:** JavaFX Desktop Application + Thymeleaf Web Application

---

## 1. Purpose

This document defines the security standards that must be followed when designing, developing, testing, and deploying the Real Estate Marketplace Management System.

The system handles sensitive information, including:

- User account information.
- Passwords and authentication sessions.
- Seller identity and verification documents.
- Property ownership and supporting documents.
- Subscription and payment records.
- Private conversations and inquiries.
- Administrative operations and audit records.

Security must be implemented at the backend level. Neither the JavaFX application nor the web interface should be trusted to enforce critical security rules independently.

**The Spring Boot backend is the central security authority for both applications.**

## 2. Core Security Principles

Every implementation must follow these principles:

1. **Defense in Depth:** Apply multiple security controls rather than relying on one mechanism.
2. **Least Privilege:** Users and system components receive only the permissions they need.
3. **Backend Enforcement:** All important authorization and business rules must be checked by the backend.
4. **Secure by Default:** New features must not expose data or operations unless explicitly authorized.
5. **Data Protection:** Sensitive information must be protected during storage and transmission.
6. **Input Validation:** Never trust data received from a browser, desktop application, or external service.
7. **Auditability:** Important security-sensitive operations must be recorded.
8. **Fail Securely:** Unexpected errors must not reveal confidential information or bypass authorization.

## 3. Application Security Architecture

The system contains two client applications and one shared backend.

```text
                 CLIENT APPLICATIONS

        JavaFX Desktop       Web Application
        Application          (Thymeleaf)
               |                  |
               |                  |
               +--------+---------+
                        |
                  HTTPS / HTTP
                        |
                        v
              SPRING BOOT BACKEND
              +-------------------+
              | Spring Security   |
              | Authentication    |
              | Authorization     |
              | Business Rules    |
              | Input Validation  |
              | API Controllers   |
              +-------------------+
                        |
                        v
                 DATA ACCESS LAYER
                 JDBC / JdbcTemplate
                        |
                        v
                   MYSQL DATABASE
```

### Mandatory rules

- Neither client application may connect directly to MySQL.
- Never store database credentials inside JavaFX or browser code.
- The backend must authenticate and authorize every protected operation.
- Hiding a button or menu item is not authorization.
- The backend must verify permissions even when the frontend has already checked them.
- Sensitive business operations must not depend on client-side calculations.

## 4. Authentication and Password Security

### 4.1 Password Storage

Passwords must never be stored as plain text.

Use Spring Security's `PasswordEncoder` with a strong adaptive password-hashing algorithm.

Recommended options:

- Argon2, where the required implementation and dependencies are available.
- BCrypt as a practical alternative.

Select one algorithm during implementation and configure its work factor appropriately.

Rules:

- Never store original passwords.
- Never log passwords.
- Never return passwords in API responses.
- Never include passwords in URLs.
- Never commit test or production passwords.
- Do not create a hardcoded default administrator password.

### 4.2 Registration & Account Verification

During registration:

1. Validate required information including email, password strength, and matching password confirmation.
2. Check whether the email or phone number already exists to guarantee one account per user.
3. Hash the password.
4. Save the user account with `PENDING_VERIFICATION` status and issue a single-use SHA-256 email verification token (`email_verification_tokens`).
5. Assign only the selected initial customer role(s) (`BUYER`, `SELLER`, or `BUYER` + `SELLER`); never allow self-assignment of `ADMIN` or `INSPECTOR`.
6. Require email verification (`AccountStatus.ACTIVE`) before login/dashboard access; buyer accounts do not require administrator approval.
7. Return a safe response without exposing sensitive account hashes or secrets.

### 4.3 Login

The backend must:

- Verify credentials securely.
- Return generic login failure messages.
- Apply rate limiting or other brute-force protection.
- Record relevant authentication events.
- Avoid revealing whether a particular email address is registered.

### 4.4 Password Reset

Password-reset functionality must:

- Use cryptographically secure, unpredictable tokens.
- Store reset tokens securely, preferably as hashes.
- Give tokens a limited expiration period.
- Make tokens single-use.
- Invalidate existing tokens after successful password reset.
- Avoid exposing whether an account exists.
- Never send the user's current password.

## 5. Session and Authentication Management

The authentication mechanism must be selected consistently for both applications.

For the Thymeleaf web application, use secure server-managed sessions unless a documented architectural decision requires otherwise.

For the JavaFX application, use a secure backend authentication mechanism appropriate to the desktop client.

### Session security requirements

- Use secure session identifiers.
- Regenerate session identifiers after authentication.
- Invalidate sessions on logout.
- Apply appropriate idle and absolute expiration limits.
- Prevent session fixation.
- Do not expose session identifiers in URLs.
- Do not store credentials in source code or ordinary configuration files.
For the JavaFX desktop application:
- Launches into a public Guest discovery mode without pre-authenticated credentials.
- Authenticates via backend `/api/v1/auth/login` (and supports `/register`, `/forgot-password`, `/reset-password`), holding the Spring Security `JSESSIONID` cookie and active `X-XSRF-TOKEN` exclusively in-memory for the running session rather than persisting plain-text passwords or long-lived tokens on disk.
- Clears all in-memory cookies, cached user identity, and session views on logout.

### Secure web cookies

For production session cookies:

- `HttpOnly` must be enabled.
- `Secure` must be enabled.
- `SameSite` must be configured appropriately.
- Cookie scope must be restricted to the required application.

Do not assume that JWT is required. JWT must not be introduced simply because the system has a REST API.

## 6. Authorization and Access Control

Use role-based access control (RBAC), supported by resource-level authorization checks.

### 6.1 Roles

The system includes the following conceptual roles, supported across **both** the Thymeleaf Web Application and the JavaFX Desktop Application:

| Role | Main access |
|---|---|
| Guest | Public property browsing, property details, public seller profiles, and static info pages |
| Buyer | Favorites, inquiries, messaging, appointments, notifications, and profile |
| Seller | Buyer features plus own seller profile, seller verification, property CRUD, subscriptions, and payments |
| Inspector | Assigned inspection activities, scheduling, and inspection report/evidence submission |
| Administrator | Authorized management operations across web (`/admin/**`) and desktop workspaces |

A user may hold multiple roles concurrently (for example Buyer + Seller, or Inspector/Admin alongside marketplace access), switching workspaces in the UI without creating separate accounts. Every workspace switch remains strictly constrained by backend role and permission checks.

Administrative permissions remain granular and separated according to responsibility (`MANAGE_USERS`, `REVIEW_SELLER`, `REVIEW_PROPERTY`, `MANAGE_PLANS`, `MANAGE_PAYMENTS`, `MANAGE_REPORTS`, `VIEW_AUDIT_LOGS`).

### 6.2 Authorization Rules

Examples:

- Buyers cannot edit another user's account.
- Sellers cannot edit another seller's properties.
- Sellers cannot approve their own verification.
- Inspectors can access only inspections assigned to them.
- Administrators can perform only operations permitted by their assigned permissions.
- Users cannot access private conversations unless they are authorized participants.
- Users cannot access private verification documents belonging to other users.
- A seller cannot publish a property unless all publication requirements are satisfied.

### 6.3 Resource-Level Authorization

Every operation involving a specific record must verify ownership or permission.

For example, when a seller requests:

`GET /api/v1/properties/{propertyId}`

The backend must determine whether the seller owns the property or has an explicitly authorized reason to access it.

Do not rely only on role checks.

### 6.4 Important Business Rule Protection

The backend must enforce:

- Seller verification requirements.
- Property verification requirements.
- Subscription eligibility.
- Listing limits.
- Payment confirmation.
- Subscription expiration and grace periods.
- Property publication and hiding rules.
- Inspection assignment permissions.
- Administrative approval permissions.

The client must never be allowed to bypass these rules by changing request parameters or modifying frontend code.

## 7. Web Application Security

The web application uses Spring Boot and Thymeleaf.

### 7.1 CSRF Protection

- Keep Spring Security CSRF protection enabled for session-based browser requests.
- Include CSRF tokens in forms and state-changing requests.
- Do not disable CSRF globally to make AJAX requests easier.
- Any exception must be documented and justified.

### 7.2 Cross-Site Scripting (XSS)

- Use Thymeleaf's escaped output mechanisms.
- Avoid rendering untrusted input as raw HTML.
- Validate and sanitize rich-text content where it is supported.
- Do not insert untrusted content directly into JavaScript.
- Apply a suitable Content Security Policy (CSP).

### 7.3 Cross-Origin Resource Sharing (CORS)

- Prefer a same-origin deployment for the Thymeleaf web application.
- If separate origins are required, allow only explicitly trusted origins.
- Do not use wildcard origins with credentialed requests.
- Do not permit unnecessary HTTP methods or headers.

### 7.4 Security Headers

Configure appropriate security headers, including:

- Content-Security-Policy.
- X-Content-Type-Options.
- Referrer-Policy.
- Frame protection through CSP `frame-ancestors` or an appropriate equivalent.
- Strict-Transport-Security in HTTPS production environments.

## 8. Database Security

The database must be accessed only through the backend data access layer.

### 8.1 SQL Injection Prevention

Use:

- JDBC PreparedStatement.
- Spring JdbcTemplate with parameterized queries.

Never build SQL queries by directly concatenating untrusted user input.

Unsafe example:

```java
String sql = "SELECT * FROM users WHERE email = '" + email + "'";
```

Safe example:

```java
String sql = "SELECT * FROM users WHERE email = ?";
```

Use parameter binding for all user-provided values.

For dynamic sorting or column names, use strict server-side allowlists because SQL identifiers cannot generally be protected by ordinary value parameters.

### 8.2 Database Credentials

- Store database credentials outside source code.
- Use environment variables or an approved secret-management solution.
- Never commit real database passwords.
- Use separate database credentials for development, testing, and production.
- Apply least-privilege database permissions.
- Do not use the MySQL root account for normal application operations.

### 8.3 Database Protection

- Use foreign keys and database constraints.
- Use transactions for sensitive multi-step operations.
- Restrict database network access.
- Protect database backups.
- Encrypt backups where appropriate.
- Test backup restoration procedures.
- Do not expose database connection details to clients.

## 9. Private Files and Document Security

The platform handles private files, including:

- Seller identity documents.
- Seller verification documents.
- Property ownership documents.
- Property verification evidence.
- Inspection reports and supporting files.

These files must not be publicly accessible by default.

### 9.1 File Storage

- Store private files outside publicly served directories.
- Use a private file-storage abstraction.
- Store file keys and metadata in MySQL, not public file URLs.
- Generate file identifiers on the backend.
- Do not use user-supplied filenames as storage paths.
- Restrict access through authenticated backend operations.

### 9.2 File Upload Validation

For every upload:

1. Check the file extension against an allowlist.
2. Validate the actual file content and detected media type.
3. Apply file-size limits.
4. Generate a safe server-side filename.
5. Reject unexpected or dangerous file types.
6. Store the file outside the public web root.
7. Scan for malware where scanning infrastructure is available.
8. Record ownership and upload metadata.

Do not trust the browser's reported content type.

### 9.3 File Download Authorization

Before allowing a download:

- Authenticate the requesting user.
- Check the user's role and resource-level permissions.
- Verify that the requested file belongs to an accessible record.
- Record sensitive document access when appropriate.

Never expose a private document through a predictable public URL.

## 10. Payment Security

The system uses online payments for seller subscriptions.

Payment processing must be controlled by the backend.

### Mandatory rules

- Never trust payment-success messages sent only by the frontend.
- Never activate a subscription simply because the user returns to a success page.
- Verify payment status through a trusted provider response or authenticated webhook.
- Verify webhook signatures using the provider's documented procedure.
- Use idempotency controls to prevent duplicate payment processing.
- Validate payment amount, currency, transaction reference, and expected subscription.
- Prevent the same payment from activating multiple subscriptions.
- Record payment events for audit and reconciliation.
- Never store card numbers, CVVs, or other sensitive card authentication data.

The selected payment provider and its exact integration requirements must be documented before implementation.

Payment credentials and webhook secrets must be stored outside source code.

## 11. Input Validation and Data Protection

All input must be validated on the backend, even if frontend validation exists.

Validate:

- Required fields.
- String length.
- Email format.
- Numeric ranges.
- Date and time values.
- Allowed enumeration values.
- File uploads.
- Property information.
- Subscription and payment references.
- Pagination and sorting parameters.

Use DTOs for incoming API requests rather than binding arbitrary request data directly to database entities.

Do not expose internal database entities unnecessarily.

### Sensitive information

Never expose:

- Password hashes.
- Authentication tokens.
- Private verification documents.
- Database credentials.
- Payment-provider secrets.
- Internal security configuration.
- Private user information to unauthorized users.

Return only the information required by the requesting operation.

## 12. API Security

All protected API endpoints must apply authentication and authorization.

Requirements:

- Use HTTPS in production.
- Validate request bodies and parameters.
- Use appropriate HTTP methods.
- Return appropriate HTTP status codes.
- Avoid exposing internal exception details.
- Apply request-size limits.
- Apply rate limits to sensitive endpoints.
- Validate pagination limits.
- Restrict administrative endpoints.
- Protect state-changing operations against CSRF where cookie-based authentication is used.

### Sensitive endpoints

Apply stronger protection to:

- Login and registration.
- Password reset.
- Seller verification.
- Document upload and download.
- Payment initiation and confirmation.
- Subscription management.
- Property approval.
- Inspection management.
- Administrative operations.

## 13. Logging and Auditing

Record important security-sensitive activities.

Examples:

- Successful and failed login attempts.
- Password reset requests and completion.
- Account status changes.
- Seller verification decisions.
- Property approval and rejection.
- Payment status changes.
- Subscription activation and expiration.
- Administrative actions.
- Private document access where appropriate.

### Logging rules

Never log:

- Plain-text passwords.
- Password reset tokens.
- Session identifiers.
- Access tokens.
- API secrets.
- Full payment card information.
- Private document contents.

Audit records should identify the actor, action, affected resource, timestamp, and relevant outcome.

Audit records should not be editable through ordinary application features.

## 14. Error Handling

Error responses must not reveal:

- SQL queries.
- Database credentials.
- Stack traces.
- Internal server paths.
- Security configuration.
- Passwords or tokens.
- Private user information.

Return clear but safe error messages.

Detailed exceptions may be recorded in protected server logs, with sensitive values removed.

## 15. Rate Limiting and Abuse Prevention

Apply rate limits to operations that may be abused, including:

- Login attempts.
- Registration.
- Password reset.
- Inquiry submission.
- Messaging.
- Document uploads.
- Payment initiation.
- Search requests where necessary.

Use appropriate account-protection controls for repeated failed login attempts.

Avoid permanent account lockouts that attackers could abuse to deny access to legitimate users.

## 16. Configuration and Secrets Management

Sensitive configuration must never be committed to GitHub.

Examples include:

- MySQL passwords.
- Payment API keys.
- Webhook secrets.
- Email-service credentials.
- Private storage credentials.
- Production signing keys.

Use environment variables or a suitable secret manager.

Provide a safe `.env.example` containing placeholder values only.

Add real `.env` files and other secret-bearing files to `.gitignore`.

Never put production secrets inside:

- Java source files.
- JavaFX configuration distributed to users.
- HTML or JavaScript.
- Public repositories.
- Documentation examples.
- Screenshots or logs.

## 17. HTTPS and Deployment Security

Production deployments must:

- Use HTTPS.
- Use valid TLS certificates.
- Redirect HTTP traffic to HTTPS.
- Enable secure cookies.
- Restrict database access to trusted application infrastructure.
- Disable development-only endpoints and configurations.
- Protect environment variables.
- Avoid exposing internal management interfaces publicly.
- Keep dependencies and server software updated.
- Apply appropriate production security headers.

Do not expose development credentials or test accounts in production.

## 18. Dependency and Source Code Security

- Use maintained and trusted dependencies.
- Prefer official Maven repositories.
- Review new dependencies before adding them.
- Avoid unnecessary libraries.
- Update vulnerable dependencies.
- Do not copy unknown code into the project without review.
- Keep dependency versions explicit and compatible with Java 25.
- Review security warnings during development.

The AI coding agent must not silently introduce new frameworks, authentication libraries, or security dependencies without explaining their purpose.

## 19. Security Testing

Security must be tested throughout development.

### Authentication tests

- Valid login succeeds.
- Invalid login fails safely.
- Passwords are not stored as plain text.
- Password-reset tokens expire.
- Logout invalidates the session.

### Authorization tests

- Buyers cannot access administrative or inspector endpoints (`/admin/**`, `/inspector/**`, `/api/v1/admin/**`, `/api/v1/inspections/**`).
- Sellers cannot edit another seller's property or assign roles.
- Inspectors can access only inspections assigned to them and cannot make final admin approval decisions.
- Unauthorized users cannot access private documents or inspection evidence.
- Users cannot access another user's private conversations.

### Input and API tests

- Invalid input is rejected.
- SQL injection attempts do not alter query behavior.
- Unauthorized requests are rejected.
- Invalid file uploads are rejected.
- Rate limits work as expected.
- Internal errors do not expose sensitive information.

### Payment tests

- Unverified payment responses cannot activate subscriptions.
- Invalid webhook signatures are rejected.
- Duplicate payment events do not cause duplicate activation.
- Incorrect amounts and transaction references are rejected.

### File security tests

- Unauthorized downloads are rejected.
- Invalid file types are rejected.
- Oversized files are rejected.
- Private files are not publicly accessible.

Use JUnit 5, Mockito, and Spring Boot Test for automated tests where appropriate.

## 20. Development Phases

Security must be implemented alongside features, not added only at the end.

| Phase | Security work |
|---|---|
| Phase 1 | Authentication, password hashing, roles, authorization |
| Phase 2 | Seller verification and private document security |
| Phase 3 | Property ownership and verification permissions |
| Phase 4 | Subscription and payment security |
| Phase 5 | Messaging, inquiries, appointments, and privacy |
| Phase 6 | Administrative permissions and audit logging |
| Phase 7 | Security testing, deployment hardening, and final review |

Each feature must include its relevant security tests before it is considered complete.

## 21. Rules for Antigravity AI Agent

The AI coding agent must follow these rules:

1. Read `PROJECT_REQUIREMENTS.md`, `TECH_STACK.md`, `ARCHITECTURE.md`, `DATABASE_DESIGN.md`, and `API_DESIGN.md` before implementation.
2. Follow the architecture and technology decisions already documented.
3. Never bypass the Spring Boot backend for database access.
4. Never implement authorization only in the frontend.
5. Never store plain-text passwords.
6. Never hardcode production credentials or secrets.
7. Never expose private documents publicly.
8. Never trust frontend payment-success responses.
9. Never use SQL concatenation with user-provided values.
10. Never disable CSRF or other security controls simply to resolve development errors.
11. Implement security tests alongside each feature.
12. Explain security-sensitive design decisions before introducing a new approach.
13. Do not silently change authentication, authorization, or payment architecture.
14. Do not claim a security feature is implemented unless its backend enforcement and tests exist.
15. Do not commit secrets, database files containing real data, or private documents to GitHub.

### Feature-by-feature Git workflow

Every completed feature must be reviewed for:

- Authentication requirements.
- Authorization rules.
- Input validation.
- Data protection.
- Error handling.
- Automated tests.

Commit and push completed features individually according to the project's deployment and GitHub workflow documentation.

## 22. Open Security Decisions

The following decisions must be confirmed before the related production features are implemented:

- Selected authentication mechanism for the JavaFX client.
- Final password-hashing algorithm and configuration.
- Session expiration and password policy.
- Payment provider and webhook verification requirements.
- Private file-storage provider.
- Malware-scanning availability.
- Email or SMS provider for verification and password reset.
- Production hosting and database infrastructure.
- Data retention and privacy requirements.
- Applicable legal and regulatory requirements for the actual launch market.

Do not invent legal compliance claims. Confirm applicable Ethiopian requirements if Ethiopia is the launch market.

## 23. Definition of Done — Security

A feature is not complete until:

- Its backend authorization is implemented.
- Its inputs are validated.
- Sensitive data is protected.
- Its errors do not reveal confidential information.
- Relevant security tests pass.
- No secrets have been committed.
- Its behavior follows this document and the project's architecture.

**Final principle:** Security is a responsibility of the entire system. The backend must enforce the rules, the database must protect stored information, and both client applications must communicate with the backend securely.