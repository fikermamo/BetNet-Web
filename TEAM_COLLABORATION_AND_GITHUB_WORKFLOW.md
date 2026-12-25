# TEAM_COLLABORATION_AND_GITHUB_WORKFLOW.md

# Real Estate Marketplace Management System
## Team Collaboration and GitHub Workflow

**Project Type:** University Software Engineering Project  
**Team Size:** 3 Members  
**Development Environment:** One shared development PC  
**Repository:** One shared GitHub repository  
**Collaboration Model:** Business Module Division  
**Version Control:** Git and GitHub  

---

# 1. Purpose of This Document

This document defines how the three team members will collaborate, divide responsibilities, develop features, manage source code, and demonstrate their individual contributions through GitHub.

The main objectives are to:

- Divide project responsibilities fairly.
- Allow all three members to contribute meaningfully.
- Maintain one integrated project instead of separate applications.
- Track individual contributions using individual GitHub accounts.
- Prevent code conflicts and accidental overwriting.
- Maintain a clean and understandable Git history.
- Integrate all modules into one working application.

This document must be followed throughout project development.

---

# 2. Team Development Model

## 2.1 Shared Development Environment

All three members will collaborate using Member 1's computer.

The team will maintain:

- One main project folder.
- One Git repository.
- One shared GitHub repository.
- Three individual GitHub accounts.
- Separate feature branches for individual contributions.

The team will not maintain three independent project copies during normal development.

### Development workflow

1. A member works on their assigned feature using the shared computer.
2. The member completes and tests the assigned work.
3. The member personally reviews their changes.
4. The member creates commits using their own Git identity.
5. The member authenticates using their own GitHub account.
6. The member pushes their feature branch.
7. A Pull Request is opened.
8. The repository owner reviews and merges the changes.

**Important:** Sharing a computer does not mean sharing GitHub identities. Every student must use their own GitHub account and verified email address when contributing.

## 2.2 Project Ownership

Member 1 will initially create and maintain the main GitHub repository.

The other two members will be added as GitHub collaborators.

All three members must use their own accounts when contributing.

No student should use another member's account to create commits or push work.

---

# 3. Team Responsibility Division

The project will use a business-module division model.

Each member is responsible for their assigned module across:

- Backend implementation.
- Database integration.
- Thymeleaf web interface.
- JavaFX administrative interface, where applicable.
- Validation and business logic.
- Testing and documentation.

No member is assigned only frontend development, backend development, or documentation.

## 3.1 Member 1 — User Accounts and Seller Verification

### Backend responsibilities

- User registration.
- Authentication and login.
- Password management.
- User profile management.
- Role and permission management.
- Seller profile management.
- Seller verification workflow.
- Verification document management.
- Account status management.

### Database responsibilities

- `users`
- `roles`
- `user_roles`
- `admin_permissions`
- `role_permissions`
- `seller_profiles`
- `seller_verification_documents`

### Thymeleaf responsibilities

- Registration page.
- Login page.
- Forgot-password page.
- User profile page.
- Seller onboarding.
- Seller verification submission.
- Verification status page.
- Account settings.
- Seller dashboard foundation.

### JavaFX responsibilities

- Admin login integration.
- User management screen.
- Seller management screen.
- Seller verification review.
- Verification document review.
- Approve/reject seller interface.
- Account suspension and reactivation interface.

### Testing responsibilities

- Registration validation.
- Login and authentication.
- Password security.
- Role and permission checks.
- Seller verification.
- Unauthorized access prevention.
- Account status management.

### Git branch

`feature/member1-identity-seller`

---

## 3.2 Member 2 — Property Management and Marketplace

### Backend responsibilities

- Property creation.
- Property editing.
- Property deletion or archival.
- Property image management.
- Property document management.
- Property verification.
- Inspection management.
- Property search and filtering.
- Favorites management.
- Listing publication status.

### Database responsibilities

- `properties`
- `property_images`
- `property_documents`
- `property_verifications`
- `property_inspections`
- `favorites`

### Thymeleaf responsibilities

- Public homepage and marketplace landing page.
- Property browsing.
- Property search.
- Property filtering.
- Property details.
- Property image gallery.
- Add property form.
- Edit property form.
- Seller property dashboard.
- My properties page.
- Favorites page.
- Public seller profile.

### JavaFX responsibilities

- Property management dashboard.
- Property review.
- Property verification review.
- Inspection management.
- Listing status management.
- Property-related reports.

### Testing responsibilities

- Property creation and editing.
- Property ownership validation.
- Property image management.
- Search and filtering.
- Property verification.
- Inspection workflows.
- Favorites.
- Listing publication eligibility.

### Git branch

`feature/member2-property-marketplace`

---

## 3.3 Member 3 — Subscriptions, Payments and Customer Engagement

### Backend responsibilities

- Subscription plan management.
- Seller subscriptions.
- Subscription renewal.
- Payment initiation.
- Payment verification.
- Payment event processing.
- Subscription expiration.
- Seven-day grace period.
- Listing limit coordination.
- Inquiries.
- Conversations.
- Messages.
- Appointments.
- Notifications.

### Database responsibilities

- `subscription_plans`
- `subscriptions`
- `payments`
- `payment_events`
- `inquiries`
- `conversations`
- `messages`
- `appointments`
- `notifications`

### Thymeleaf responsibilities

- Subscription plans page.
- My subscription page.
- Upgrade and renewal pages.
- Payment interface.
- Payment result page.
- Payment history.
- Buyer and seller inquiries.
- Conversations.
- Messaging interface.
- Appointment booking and management.
- Notifications page.

### JavaFX responsibilities

- Subscription management.
- Subscription plan management.
- Payment monitoring.
- Payment detail review.
- Inquiry management.
- Appointment management.
- Notification monitoring.
- Revenue reports.
- Subscription statistics.

### Testing responsibilities

- Subscription eligibility.
- Payment verification.
- Duplicate payment event prevention.
- Subscription activation.
- Subscription expiration.
- Grace-period behavior.
- Listing limit coordination.
- Messaging authorization.
- Appointment management.
- Notification delivery.

### Git branch

`feature/member3-subscriptions-payments`

**Payment provider note:** The actual payment provider has not yet been selected. Implement a payment-provider abstraction and use a test or sandbox implementation until the team agrees on the provider.

---

# 4. Shared Application UI Responsibilities

The project contains two client applications:

1. Thymeleaf web application for visitors, buyers and sellers.
2. JavaFX desktop application for administrators and authorized internal staff.

Both applications use the same Spring Boot backend and MySQL database.

## 4.1 Shared Thymeleaf UI

The team must maintain one consistent website design.

| Shared component | Main responsibility |
|---|---|
| Website color palette | All members agree |
| Typography | All members agree |
| Website header | Member 2 |
| Website footer | Member 2 |
| Main navigation | Member 2 |
| Homepage and marketplace layout | Member 2 |
| Seller dashboard foundation | Member 1 |
| Seller account and verification screens | Member 1 |
| Property screens | Member 2 |
| Subscription and communication screens | Member 3 |

All members must reuse shared templates and fragments.

Do not create duplicate headers, footers, navigation bars, or seller dashboard layouts.

## 4.2 Shared JavaFX UI

The JavaFX application is an administration-only desktop application.

| Shared component | Main responsibility |
|---|---|
| JavaFX application shell | Member 1 |
| Admin login integration | Member 1 |
| Main sidebar | Member 1 |
| Shared dashboard layout | Member 1 |
| Common JavaFX CSS | All members agree |
| User administration screens | Member 1 |
| Property administration screens | Member 2 |
| Subscription and payment screens | Member 3 |

Every module must integrate into the same JavaFX application.

Do not create three independent JavaFX applications.

## 4.3 Shared UI Rules

All members must follow these rules:

- Follow the agreed design system.
- Reuse shared components.
- Maintain consistent colors, spacing, typography and button styles.
- Use responsive layouts for web pages.
- Use consistent JavaFX layouts.
- Avoid duplicate navigation and layout components.
- Maintain consistent naming conventions.
- Ensure forms have proper validation and error messages.
- Display loading, success, empty and error states where appropriate.
- Ensure screens communicate with the backend rather than using permanent mock data.

---

# 5. Cross-Module Dependencies

Although responsibilities are divided, the modules are connected.

Members must coordinate before implementing shared business rules.

## 5.1 Property Publication Eligibility

A property can be published only when all required conditions are satisfied:

1. The seller is approved.
2. The property is approved.
3. The subscription is eligible.
4. The seller has available listing capacity.
5. The listing satisfies the platform's publication rules.

Module ownership:

- Member 1: Seller approval status.
- Member 2: Property approval and listing status.
- Member 3: Subscription eligibility and listing limits.

The final publication decision must be enforced by the Spring Boot backend.

Neither Thymeleaf nor JavaFX should independently bypass these rules.

## 5.2 Shared Backend Responsibilities

The following must be coordinated:

- Authentication and security configuration.
- Shared API response structures.
- Common DTOs.
- Global exception handling.
- Database migration ordering.
- Shared validation rules.
- User and seller identity relationships.
- File upload and storage services.
- Audit logging.
- Application configuration.

No member should independently modify shared infrastructure without informing the team.

---

# 6. GitHub Repository Setup

## 6.1 Repository Creation

Member 1 will:

1. Create a GitHub repository.
2. Use a clear repository name, such as `Real-Estate-Marketplace`.
3. Add an appropriate project description.
4. Invite Members 2 and 3 as collaborators.
5. Ensure both members accept their invitations.
6. Create the initial project structure.
7. Add the initial documentation and `.gitignore`.
8. Push the initial project setup.

Recommended repository visibility: Private during development, unless the lecturer requires a public repository.

## 6.2 Individual GitHub Accounts

Each member must:

- Have an individual GitHub account.
- Use their own verified email address.
- Accept the repository collaboration invitation.
- Use their own account to authenticate pushes.
- Create and maintain their own commits.

GitHub identifies commits using the commit author's name and email, while push authentication identifies the account performing the push.

Both must be correct.

---

# 7. Git Branching Strategy

The repository will use:

- `main` — stable integrated project.
- `feature/member1-identity-seller` — Member 1.
- `feature/member2-property-marketplace` — Member 2.
- `feature/member3-subscriptions-payments` — Member 3.

Temporary branches may be created for smaller features when needed.

## 7.1 Branch Rules

- Never develop directly on `main`.
- Each member must work on their assigned branch.
- Do not push unfinished or untested work to `main`.
- Coordinate shared-file changes.
- Pull the latest integrated changes before starting new work.
- Resolve conflicts carefully.
- Do not overwrite another member's work.

## 7.2 Initial Branch Creation

After the initial repository is pushed:

```bash
git switch -c feature/member1-identity-seller
```

Create the other branches from the updated `main` branch:

```bash
git switch main
git pull origin main

git switch -c feature/member2-property-marketplace
```

```bash
git switch main
git pull origin main

git switch -c feature/member3-subscriptions-payments
```

Each member must verify that their branch exists on the shared repository.

---

# 8. Working on One Shared PC

Since all three students use the same computer, the team must coordinate local Git operations carefully.

## 8.1 Work Session Rules

Before a member starts:

1. Confirm which member is working.
2. Check the current Git branch.
3. Confirm the working tree is clean or understand any existing changes.
4. Confirm the Git author identity.
5. Start implementing only the assigned work.

Before another member takes over:

1. Finish the current task.
2. Run relevant tests.
3. Review changed files.
4. Stage only the intended files.
5. Create the commit.
6. Push using the correct member's GitHub account.
7. Confirm the push succeeded.
8. Switch to the next member's branch.

Only one member should actively modify the shared working directory at a time.

## 8.2 Configure Git Identity

Before creating commits, each member must configure their own identity.

Member 1:

```bash
git config user.name "MEMBER_1_NAME"
git config user.email "MEMBER_1_VERIFIED_EMAIL"
```

Member 2:

```bash
git config user.name "MEMBER_2_NAME"
git config user.email "MEMBER_2_VERIFIED_EMAIL"
```

Member 3:

```bash
git config user.name "MEMBER_3_NAME"
git config user.email "MEMBER_3_VERIFIED_EMAIL"
```

Use the email address verified on the corresponding GitHub account.

These settings are local to the current repository if the commands are executed inside the project folder.

Check the configured identity:

```bash
git config user.name
git config user.email
```

Do not use another student's identity.

## 8.3 GitHub Authentication

Install GitHub CLI:

https://cli.github.com/

Authenticate each member's GitHub account using:

```bash
gh auth login
```

Repeat for all three accounts.

Check configured accounts:

```bash
gh auth status
```

Configure Git to use GitHub CLI authentication:

```bash
gh auth setup-git
```

Before pushing, select the correct account:

```bash
gh auth switch --user MEMBER_GITHUB_USERNAME
```

Verify the active account:

```bash
gh auth status
```

The member whose commit is being pushed must authenticate using their own GitHub account.

Do not share passwords, authentication tokens or browser sessions.

---

# 9. Standard Feature Development Workflow

Every member must follow the same workflow.

## Step 1: Select the assigned feature

Examples:

- Member 1: Seller registration.
- Member 2: Property search.
- Member 3: Subscription management.

## Step 2: Check the correct branch

```bash
git branch
```

Switch to the member's assigned branch if necessary.

## Step 3: Check project status

```bash
git status
```

Never discard unfamiliar changes without confirming who created them.

## Step 4: Implement the feature

Work within the assigned module.

Follow:

- `PROJECT_REQUIREMENTS.md`
- `TECH_STACK.md`
- `ARCHITECTURE.md`
- `DATABASE_DESIGN.md`
- `API_DESIGN.md`
- `SECURITY.md`
- `TESTING_STRATEGY.md`

## Step 5: Test the feature

Run relevant unit and integration tests.

Check both successful and unsuccessful scenarios.

## Step 6: Review changed files

```bash
git status
git diff
```

Ensure that only intended files are included.

## Step 7: Stage changes

Prefer staging specific files:

```bash
git add path/to/changed/file
```

Or stage all reviewed changes:

```bash
git add .
```

## Step 8: Commit the work

```bash
git commit -m "feat(module): describe implemented feature"
```

## Step 9: Authenticate using the member's GitHub account

```bash
gh auth switch --user MEMBER_GITHUB_USERNAME
```

## Step 10: Push the feature branch

```bash
git push -u origin BRANCH_NAME
```

For subsequent pushes:

```bash
git push
```

## Step 11: Open a Pull Request

Open the shared repository on GitHub.

Create a Pull Request:

- Base branch: `main`
- Compare branch: the member's feature branch.

Describe the implemented feature, changed files, tests performed and any known limitations.

## Step 12: Review and merge

Member 1 coordinates integration.

The relevant module owner should explain and demonstrate their implementation.

After review and successful testing, merge the Pull Request.

---

# 10. Commit Message Convention

Use clear and descriptive commit messages.

Format:

`type(module): description`

Recommended types:

| Type | Meaning |
|---|---|
| `feat` | New feature |
| `fix` | Bug fix |
| `ui` | User interface changes |
| `test` | Tests |
| `refactor` | Code restructuring |
| `docs` | Documentation |
| `style` | Formatting and styling |
| `chore` | Configuration and maintenance |

Examples:

```bash
git commit -m "feat(auth): implement user registration"
```

```bash
git commit -m "ui(property): create property details page"
```

```bash
git commit -m "feat(subscription): implement plan selection"
```

```bash
git commit -m "test(payment): add payment verification tests"
```

```bash
git commit -m "fix(property): prevent unauthorized property updates"
```

Avoid meaningless commit messages such as:

- `update`
- `done`
- `final`
- `changes`
- `project work`
- `test commit`

Every commit should represent a meaningful piece of work.

---

# 11. Pull Request Requirements

Every Pull Request must contain:

1. Feature name.
2. Responsible team member.
3. Description of the implementation.
4. Files and modules changed.
5. Database changes, if any.
6. API changes, if any.
7. Tests performed.
8. Screenshots for significant UI changes.
9. Known issues or unfinished work.

## Pull Request Checklist

- [ ] Feature follows the project requirements.
- [ ] Correct architecture and module boundaries are followed.
- [ ] No unrelated files were modified.
- [ ] Tests pass.
- [ ] Database migrations are included when required.
- [ ] No credentials or secrets are committed.
- [ ] UI follows the shared design system.
- [ ] No existing feature was unintentionally broken.
- [ ] Member's own contributions are clearly identifiable.

Do not merge unfinished work simply to increase contribution counts.

---

# 12. Database Collaboration Rules

All members work with one shared database design.

Rules:

1. Follow `DATABASE_DESIGN.md`.
2. Use Flyway for database schema changes.
3. Never modify an already-applied migration.
4. Create new migration files for schema changes.
5. Coordinate migration version numbers.
6. Use descriptive migration names.
7. Test migrations before merging.
8. Never use production data for development.
9. Avoid independently creating duplicate tables.
10. Coordinate changes to shared relationships and foreign keys.

Migration naming example:

```text
V1__create_initial_schema.sql
V2__create_seller_verification_tables.sql
V3__create_property_tables.sql
V4__create_subscription_tables.sql
V5__create_payment_tables.sql
```

The final migration sequence must be coordinated with the actual implementation order.

---

# 13. Shared Files and Conflict Prevention

Some files are used by multiple modules.

Examples:

- `pom.xml`
- Spring Security configuration.
- Global exception handler.
- Common API response classes.
- Shared DTOs.
- Database migration configuration.
- Thymeleaf shared fragments.
- JavaFX application shell.
- Global CSS files.

Rules:

- Inform the team before modifying shared files.
- Avoid simultaneous editing.
- Discuss changes before committing.
- Keep changes focused.
- Review shared-file modifications carefully.
- Do not replace another member's implementation without discussion.

Member 1 coordinates shared infrastructure changes, but all members are allowed to contribute through reviewed changes.

---

# 14. Integration and Testing

The team must integrate modules incrementally.

Do not wait until the entire project is complete before integration.

Recommended integration order:

1. Project foundation and common configuration.
2. Authentication and user management.
3. Seller verification.
4. Property management.
5. Property verification.
6. Subscription and payment integration.
7. Listing eligibility.
8. Inquiries and messaging.
9. Appointments and notifications.
10. Administrative reporting.
11. Full web and desktop integration.

## Integration responsibilities

| Responsibility | Owner |
|---|---|
| Repository coordination | Member 1 |
| Authentication integration | Member 1 |
| Marketplace integration | Member 2 |
| Subscription integration | Member 3 |
| Cross-module publication rules | All three |
| Final web testing | All three |
| Final JavaFX testing | All three |
| Final system testing | All three |

---

# 15. Contribution Authenticity and Academic Integrity

The project must demonstrate genuine contributions from all three students.

Each member must:

- Implement their assigned features.
- Understand their own code.
- Explain their implementation during evaluation.
- Create their own commits.
- Use their own GitHub identity.
- Participate in code reviews.
- Participate in testing and integration.
- Be able to demonstrate their work.

Do not:

- Create artificial commits.
- Copy another member's commits and claim them as original work.
- Change author names to misrepresent authorship.
- Share GitHub credentials.
- Commit code that the assigned member cannot explain.

The objective is to maintain an accurate development history, not simply to maximize commit counts.

---

# 16. Development Phases

## Phase 1 — Shared Foundation

All three members:

- Review project documentation.
- Confirm the application architecture.
- Agree on UI design systems.
- Review the database design.
- Set up GitHub.
- Create project structure.
- Configure development tools.

## Phase 2 — Module Development

Members implement their assigned responsibilities.

Member 1:
- Authentication.
- Accounts.
- Seller verification.

Member 2:
- Marketplace.
- Property management.
- Property verification.

Member 3:
- Subscriptions.
- Payments.
- Customer engagement.

Each member develops backend functionality, relevant web and desktop interfaces, and tests.

## Phase 3 — Module Integration

- Merge completed features.
- Resolve conflicts.
- Connect modules.
- Verify shared business rules.
- Test cross-module workflows.

## Phase 4 — Complete Application Testing

- Test the Thymeleaf website.
- Test the JavaFX desktop application.
- Test Spring Boot APIs.
- Test MySQL integration.
- Test authentication and authorization.
- Test publication eligibility.
- Test payment and subscription workflows.

## Phase 5 — Final Preparation

- Fix remaining bugs.
- Complete documentation.
- Prepare test scenarios.
- Prepare screenshots.
- Prepare the final presentation.
- Verify GitHub contribution history.
- Prepare the final project demonstration.

---

# 17. Definition of Done

A feature is considered complete only when:

- Its requirements are understood.
- Its backend implementation works.
- Its database integration works.
- Its relevant user interface is implemented.
- Validation and authorization are enforced.
- Relevant tests pass.
- It follows the architecture.
- It has been reviewed.
- Its changes are committed.
- Its branch is pushed.
- Its Pull Request is reviewed and merged.

A screen that only looks correct but does not work with the backend is not considered a completed feature.

---

# 18. Important Instructions for Antigravity

When assisting with this project:

1. Respect the three-member responsibility division.
2. Do not implement all modules under one member's ownership.
3. Keep the code organized by the established architecture.
4. Do not create separate web applications for each member.
5. Do not create separate JavaFX applications for each member.
6. Maintain one shared Thymeleaf website.
7. Maintain one shared JavaFX administration application.
8. Do not change the agreed technology stack without approval.
9. Do not introduce ORM-based persistence as a replacement for the agreed JDBC approach without lecturer approval.
10. Do not commit or push code automatically.
11. Do not modify Git branches or overwrite existing changes without explicit approval.
12. Do not generate fake commits or attribute code to another student.
13. Keep database migrations coordinated.
14. Test each implemented feature.
15. Preserve existing project documentation and decisions.
16. Implement features incrementally rather than generating the entire project at once.

---

# 19. Final Team Agreement

All three team members agree to:

- Follow the assigned business-module responsibilities.
- Collaborate using one shared development PC.
- Maintain one integrated project.
- Use individual GitHub accounts.
- Create authentic individual commits.
- Work with feature branches.
- Submit Pull Requests for review.
- Follow the shared architecture and UI design.
- Coordinate changes affecting other modules.
- Participate in testing and integration.
- Understand and defend their own contributions.

**Final Development Principle:**

One project. One shared codebase. Three responsible contributors. Two integrated applications. One shared backend and database.

The success of this project depends on collaboration, clear ownership, genuine contributions and continuous integration.