# UI/UX Guidelines — Real Estate Marketplace Management System

**Version:** 1.2 (Canonical UI/UX Specification — UI UX Pro Max Integration)  
**Status:** Approved Canonical Guide  
**Companion Specifications:**
- [.agents/skills/ui-ux-pro-max/SKILL.md](../.agents/skills/ui-ux-pro-max/SKILL.md) — Primary UI/UX design intelligence skill (style, typography, layout, chart, UX/accessibility, and JavaFX guidance)
- [design/DESIGN.md](../design/DESIGN.md) — Authoritative Bet Net color tokens, WCAG pairings, typography scale, and platform rules
- [design/README.md](../design/README.md) — Visual reference boards

---

## 1. Design Vision & Product Direction

Create a trustworthy, modern, and composed real estate marketplace serving visitors, buyers, sellers, authorized representatives, and platform administrators across two connected applications backed by one Spring Boot + MySQL core:

1. **Thymeleaf Web Application** (Spring Boot + Spring MVC + Thymeleaf + HTML5 + CSS3 + JavaScript) serving **Guest, Buyer, Seller, Inspector (`/inspector/**`), and Administrator (`/admin/**`)** interfaces.
2. **JavaFX Desktop Application** (JavaFX 25 + FXML + JavaFX CSS) serving **Guest, Buyer, Seller, Inspector, and Administrator** through native desktop role-aware workspaces connected strictly over REST APIs.

Both applications share one coherent identity: **Architectural, trustworthy, composed, and precise**—defined in [design/DESIGN.md](../design/DESIGN.md) under `## Direction`.

### Configurable Brand Identity
- Approved brand name: **Bet Net** (`BET NET`), with the approved logo asset at [design/bet-net-logo.jpg](../design/bet-net-logo.jpg).
- Working placeholder names (`EstatePro`, `RealEstate Pro`, `HomeVista`) shown on the layout reference boards must not be used.
- Keep the brand name centrally configurable (`application.properties` / JavaFX config defaulting to `Bet Net`) rather than hardcoding string literals across individual templates or FXML files.

---

## 2. Core Design Discipline & Brand Lock

Every UI implementation or edit must obey these non-negotiable standards alongside **UI UX Pro Max** recommendations:

1. **Approved Brand Palette & Token-Only Colors:**
   - Always preserve the approved palette defined in [design/DESIGN.md](../design/DESIGN.md) (`#10233F` Navy, `#09172B` Deep Navy, `#2563EB` Royal Blue, `#C99A45` Gold, `#E9C982` Light Gold, `#F7F6F2` Warm Ivory, `#FFFFFF` White) via `tokens.css` (Web) or `admin-tokens.css` (JavaFX).
   - Never replace the approved palette with an automatically generated palette without explicit user approval, and never embed raw hex colors, Tailwind classes, or `rgb()`/`hsl()` literals inside Thymeleaf templates or `.fxml` files.
   - Keep Warm Gold (`#C99A45`) and Royal Blue (`#2563EB`) accents focused on high-value CTAs and interactive focus/active states; White (`#FFFFFF`) and Warm Ivory (`#F7F6F2`) dominate workspaces, framed by Primary/Deep Navy (`#10233F` / `#09172B`).
2. **WCAG-Verified Contrast Pairings & Accessible Text Variants:**
   - **Gold (`#C99A45`)** buttons/highlights MUST use dark navy foreground text (`#10233F` = `6.14:1` or `#172235` = `6.22:1`), NEVER `#FFFFFF` (`2.56:1` fail).
   - **Gold (`#C99A45`) / Light Gold (`#E9C982`)** text/icons are permitted ONLY on `#10233F` or `#09172B` dark backgrounds, NEVER on `#FFFFFF` or `#F7F6F2`.
   - **Warning (`#D97706`) / Info (`#0284C7`) / Muted (`#64748B`):** Preserve original hexes for icons, dots, and borders; use the approved darker accessible text variants from `design/DESIGN.md` (`#92400E` warning text, `#0369A1` info text, `#475569` muted text on `#F7F6F2` Warm Ivory) for small text and badges.
   - **Approved Domain Status Badges:** Meaningful status badges (`Approved`, `Pending`, `Rejected`, `For Sale`, `Sold`, `Active`, `Suspended`, `Expired`, `Under Review`, payment & subscription statuses) are required and must use the WCAG-verified text/surface tokens in `design/DESIGN.md`. Marketing hype pills (`NEW`, `POPULAR`, `FEATURED`, `AI-POWERED`) remain prohibited.
3. **Clean Real-Estate Craft & Visual Restraint:**
   - Avoid decorative aurora/mesh glows, heavy ambient shadows, and layout-shifting `transition: all` CSS rules.
   - Only apply a dark neutral photo scrim (`--color-scrim`) over property/hero photos strictly for text legibility.
4. **Domain-Appropriate Layouts (Avoid Repetitive AI Templates):**
   - Use **UI UX Pro Max** style, landing, dashboard, and JavaFX searches to select purposeful compositions for real estate discovery, seller workflows, and internal admin verification queues.
   - Reserve elevated cards for separable domain objects (properties, subscription plans, saved items, appointments, KPI cards), vary adjacent page sections, and avoid repetitive 3-column feature-icon cards.
5. **Typography & Tabular Figures:**
   - Strictly `Manrope` (headings) + `Inter` (body, forms, tables, numbers) with system fallbacks.
   - Use sentence case cleanly across headings, buttons, and form labels, and apply `tabular-nums` (Web) and right-aligned columns (JavaFX) to all prices, metrics, percentages, and dates.
6. **Honest Content & Realistic Copy:**
   - Zero `lorem ipsum`, zero `"John Doe"` / `"Acme"`, zero placeholder board names (`EstatePro`, `RealEstate Pro`, `HomeVista`), and zero emojis in UI chrome.
   - Only display counts, prices, currencies, and statistics backed by actual backend data (or clearly identified seed data during development, never fabricated marketing claims like `"10K+ Properties"`).

---

## 3. UI UX Pro Max Design Workflow (Thymeleaf & JavaFX)

Before building or updating any Web page or JavaFX screen, follow this 4-step workflow:

### Step 1 — Analyze Requirements & Architecture
- Identify the user role (Visitor, Buyer, Seller, Inspector, Admin), focal action, and backend endpoints/models from `ARCHITECTURE.md` and `API_DESIGN.md`.
- Inspect `design/DESIGN.md` and relevant visual reference boards under `design/`.

### Step 2 — Query UI UX Pro Max (`search.py`)
Use `.\.venv\Scripts\python.exe .agents\skills\ui-ux-pro-max\scripts\search.py` to research layout patterns, styles, typography scale, chart choices, and UX accessibility details without overriding the Bet Net palette:
- **Layout & Domain Patterns:** `--domain landing`, `--domain product`, `--domain style`, `--domain chart` (for admin/seller analytics).
- **Accessibility & Interaction Outcomes:** `--domain ux` (e.g., `"error summary validation"`, `"focus not obscured"`, `"table filter pagination"`).
- **Desktop JavaFX Guidance:** `--stack javafx` (enterprise `TableView` density, split verification panes, keyboard navigation).
- **Web Stack Adaptation:** Convert any Web CSS guidance strictly into semantic HTML5 + Thymeleaf fragments + vanilla CSS3 (`tokens.css`) + minimal JS. Do **not** generate React, Next.js, or Tailwind utility classes.

### Step 3 — Build with Reusable Components & Tokens
- **Thymeleaf Web:** Reuse `fragments/head.html`, `fragments/header.html`, `fragments/footer.html`, `fragments/seller-sidebar.html`, and future shared fragments (`property-card`, `pagination`, `empty-state`, `confirm-dialog`), styled solely with `tokens.css` and modular stylesheets on the 8-point spacing grid (`4/8/16/24/32/48/64px`).
- **JavaFX Desktop:** Build `BorderPane` / split-pane `.fxml` views styled with `admin-tokens.css` and `admin-components.css`, keeping FXML controllers strictly presentation-only (`Platform.runLater` / async REST API calls).

### Step 4 — Platform-Appropriate Verification
Run the Web or JavaFX review workflow defined in **Section 6** below before considering the screen complete.

---

## 4. Thymeleaf Website Specifications (Spring Boot + Spring MVC)

All public and authenticated web pages share one consistent shell (`fragments/header.html`, `fragments/footer.html`, `tokens.css`) and reusable components (`property-card`, `pagination`, `empty-state`, `confirm-dialog`).

### Public & Discovery Pages
1. **Homepage (Consolidated Structure):** Combine related discovery and trust content into a visually balanced, spacious, non-repetitive homepage without repetitive 3-column icon-card layouts:
   - Main navigation + Hero with high-quality photography and embedded property search bar (primary focal action).
   - Open hairline trust & platform assurance strip (verified listings, seller verification, secure payments).
   - Featured verified properties grid + quick property category filters/links.
   - Consolidated "How the marketplace works" & "Why choose the platform" split layout + Featured verified sellers/agents.
   - Restrained Deep Navy call-to-action band + Footer.
   *(Real estate photography and approved brand assets will be supplied prior to implementation; never invent a final brand identity or present temporary placeholders as approved assets.)*
2. **Property Listings Page:** Search bar, location/type/price/bed/bath/amenity filters, sort controls, grid/list toggle, reusable property cards (main image, title, location, backend price/currency, type, beds, baths, area, status indicator, favorite action), pagination, empty/error states.
3. **Property Details Page:** Breadcrumb, hero gallery (photography as primary focus), title, location, backend price, specs, description, amenities, seller card + seller verification status, Contact Seller / Send Inquiry / Schedule Appointment / Favorite actions, similar properties.
4. **Public Seller Profile:** Seller name, image/logo, approved verification indicator, description, active listings, contact actions. **Never** expose private verification documents.
5. **Static Information Pages:** Consistent editorial layout (`65–75ch` readable line width) for `/about`, `/how-it-works`, `/contact`, `/faq`, `/terms`, and `/privacy` (no invented legal claims).

### Authentication & Onboarding Pages
6. **Authentication:** Login, Registration (supports unified buyer/seller role model), Forgot Password, Password Reset, Verification Status, Access Denied. Clear `<label for>` fields, inline validation, helpful error states.
7. **User Profile:** Profile photo, name, contact details, account status, profile edit form, password & security settings.
8. **Seller Onboarding:** Seller type selection, personal/business info, contact info, required verification info, document upload with progress/validation, submission confirmation, verification status tracking *(kept strictly separate from property verification)*.

### Seller & Buyer Authenticated Workspace
Uses a persistent Deep Navy (`#09172B`) sidebar (`Overview`, `My Properties`, `Add Property`, `Favorites`, `Inquiries`, `Messages`, `Appointments`, `Subscription`, `Notifications`, `Profile`, `Settings`, `Logout`) collapsing into an accessible drawer on mobile:
9. **Seller Dashboard (Overview):** Contextual title (`Seller Overview`), backend-backed KPI summary (Total Properties, Active Listings, Pending Properties, Property Views, Inquiries) + recent activity feed (no greeting headlines, no sparklines inside KPI boxes).
10. **My Properties:** Filterable property list with thumbnail, title, price, verification status, publication status, last updated, Edit/View actions, pagination.
11. **Add / Edit Property:** Multi-section structured form (1. Basic info, 2. Property type, 3. Location, 4. Price, 5. Specifications, 6. Description, 7. Amenities, 8. Images, 9. Supporting documents, 10. Review & submit), draft saving where supported, upload progress & validation feedback.
12. **Favorites:** Saved property cards, remove favorite action, view property action, empty state.
13. **Subscription Plans:** Clear plan comparison layout (name, backend price & currency, billing interval, listing limit, features, Select/Upgrade action). Max 1 highlighted tier; **never** invent currency or fake pricing.
14. **My Subscription:** Current plan, status, start/renewal dates, grace-period indicator if applicable, listing capacity usage, Upgrade/Renew actions, subscription history table.
15. **Payment Pages:** Selected subscription, backend amount & currency, payment method, status, reference, result, payment history. **Never** show payment success before trusted backend verification confirms it.
16. **Inquiries:** Inquiry list with property reference, buyer info, status, date, Open Conversation action.
17. **Messaging:** Two-panel layout—left conversation list + search + recent activity; right conversation header + message history + timestamps + message states + composer. Stacks cleanly on mobile (`< 768px`).
18. **Appointments:** Calendar + upcoming appointments list, property reference, participants, date/time, status, Reschedule/Cancel actions where permitted.
19. **Notifications:** List with unread dot indicator, category, date, related record link, Mark as Read action.

### Inspector & Administrator Web Portals (`/inspector/**`, `/admin/**`)
Authenticated staff (`INSPECTOR` / `ADMIN`) gain dedicated web workspace navigation links while preserving server-enforced `@PreAuthorize` and URL guards:
20. **Inspector Web Portal (`/inspector/inspections`, `/inspector/inspections/{id}`):** Assigned inspection queue, status/date scheduling, structured inspection findings form, and multipart evidence upload/download.
21. **Admin Web Portal (`/admin/**`):** Permission-scoped sidebar (`Dashboard`, `Users & Roles`, `Seller Reviews`, `Properties`, `Property Verifications`, `Inspections`, `Subscriptions`, `Payments`, `Moderation Reports`, `Engagement`, `Audit Logs`) sharing the Deep Navy `#09172B` + Warm Ivory `#F7F6F2` hierarchy, `tabular-nums` tables, confirmation modals, and CSV/audit inspection views.

---

## 5. JavaFX Desktop Application Specifications (JavaFX 25 + FXML)

Serves **all roles** (`Guest / Visitor`, `Buyer`, `Seller`, `Inspector`, `Administrator`) as a native desktop application communicating **strictly via Spring Boot REST APIs** (never direct MySQL/JDBC). Uses one `BorderPane` shell (`admin-tokens.css`, `admin-components.css`, shared sidebar & topbar with a role workspace switcher showing only permitted workspaces).

### Public, Auth & Customer Desktop Workspaces
- **Guest Public Marketplace (Default Launch View):** Top sign-in / create-account actions, public property discovery grid/list with search and filters, property detail gallery + similar listings, public seller catalog, and platform info pages.
- **Auth & Account Settings:** Sign-in, registration, forgot/reset password, user profile, security password update, and notification center (`markRead` / `markAllRead`).
- **Buyer Workspace:** Buyer overview, saved Favorites list, Inquiries & two-panel Messaging thread view, Viewing Appointments (request/cancel), and property reporting.
- **Seller Workspace:** Seller overview & backend portfolio metrics, Seller Onboarding & multipart verification document upload, My Properties list, structured Property Editor (draft/edit/submit/images/private docs), Subscription plans & Sandbox Payment checkout + history, plus seller-side Inquiries, Messaging, and Appointments.

### Inspector & Administrator Desktop Workspaces (Retained & Integrated)
- **Admin Dashboard, User & Role Management, Seller & Property Verification Queues, Property Moderation, Inspection Assignment/Submission, Subscription Plans & Monitoring, Payment Monitoring, Reports & Analytics, Audit Logs.**

1. **Login / Account Dialog:** Clean centered card on `#F7F6F2` / `#09172B`, configurable brand lockup, identifier, password, inline validation, register/reset flows, and in-memory session/CSRF handling.
2. **Admin Dashboard:** Backend-driven stats (Total Users, Total Properties, Pending Verifications, Active Subscriptions, supported Revenue), one primary focal chart paired with Recent Platform Activities table/list.
3. **User Management:** Search, role filter, status filter, `TableView`, detail drawer/pane, Activate/Suspend confirmation dialog with permission checks.
4. **Seller Management:** Seller list, seller type, verification status, verification history, Approve/Reject/Suspend controls.
5. **Seller Verification Review:** Split layout—seller details & submitted document list + document preview alongside review notes, Approve/Reject actions, and status history *(restricted to authorized admins)*.
6. **Property Management:** Searchable/filterable `TableView`, property image preview, owner info, verification & publication status, administrative actions.
7. **Property Verification:** Verification queue, property details, submitted documents & verification evidence, reviewer notes, Approve/Reject actions, verification history.
8. **Inspection Management:** Inspection list, inspector assignment, property details, scheduled date, inspection status, report preview, review workflow.
9. **Subscription Management:** Plans list, plan configuration form, active subscriptions table, seller info, renewal & grace-period tracking.
10. **Payment Monitoring:** Payment records, references, backend amount & currency, provider, status, related subscription, event history. *Admins must never manually mark unverified external payments as successful outside the approved verification flow.*
11. **Inquiry & Appointment Management:** Filterable inquiry/appointment tables, participants, property references, role-permitted administrative actions.
12. **Notifications:** Notification records, delivery status, recipient, category, timestamp, related event.
13. **Reports & Analytics:** User growth, property growth, subscription trends, revenue, verification stats, property distribution—using restrained Navy/Blue/semantic charts + export actions where approved.
14. **Admin Settings:** Admin profile, account settings, permission-aware application config, audit info *(never expose system secrets)*.

---

## 6. Design Quality Control & Review Process

### A. Thymeleaf Web Review Method
1. **Zero-Dependency Token & Guardrail Scan:** Run `node scripts/design-scan.mjs` to verify CSS custom property usage from `tokens.css` (zero raw hexes in templates/pages), zero Tailwind classes, zero banned placeholder names or marketing hype pills (`NEW`/`POPULAR`/`FEATURED`), and valid 4/8px spacing. Also verify semantic HTML5 tags, `<label for>`, and `tabular-nums`.
2. **Multi-Viewport Browser Verification:** Start the Spring Boot app and inspect every modified page in a real browser (DevTools responsive mode) at **`360px`**, **`768px`**, **`1024px`**, and **`1440px`**:
   - Confirm zero horizontal overflow (`document.documentElement.scrollWidth <= window.innerWidth`).
   - Confirm keyboard navigation (`Tab`, `Enter`, `Escape`) and visible `#2563EB` focus rings.
   - Verify loading, empty, validation error, and success states.
3. **Package Restriction:** Do **not** install Playwright, Chromium, or external Node packages without explicit user approval.

### B. JavaFX Desktop Review Method
*(Do NOT apply Playwright, DOM scrollWidth, or mobile `360px` rules to JavaFX.)*
1. **FXML & CSS Audit:** Run `node scripts/design-scan.mjs` on `.fxml` and JavaFX CSS files to confirm zero inline color hexes (`style="-fx-background-color: #..."`), shared CSS classes from `admin-tokens.css` / `admin-components.css`, and zero business/HTTP logic inside controllers.
2. **Scene Builder `27.0.0` Structural Inspection:** Open `.fxml` views in Scene Builder to confirm spacing (8px grid), alignment, `AnchorPane`/`HBox`/`VBox`/`GridPane` grow priorities, and clean preview rendering.
3. **Live Desktop Runtime Inspection (`mvn javafx:run`):** Launch the JavaFX 25 application and test at **`1280x720`**, **`1440x900`**, and maximized window sizes:
   - Confirm sidebar persistence, `TableView` column resizing without clipped text, right-aligned numeric columns, empty/loading placeholders, modal confirmation dialogs, and keyboard focus (`Tab` order + `:focused` ring).

### C. Pre-Completion Design Checklist
- [ ] UI UX Pro Max guidance & configurable Bet Net brand identity preserved (no hardcoded brand name)
- [ ] Approved color tokens & WCAG contrast pairing rules verified
- [ ] Typography (`Manrope` + `Inter`), sentence case, and `tabular-nums` applied
- [ ] 8-point spacing grid consistent across sibling elements
- [ ] Reusable Thymeleaf fragments or FXML includes used (no duplicated components)
- [ ] Realistic domain data or honest empty states (no `lorem`, fake counts, or greetings)
- [ ] Loading, empty, error, disabled, hover, and focus states implemented
- [ ] Platform-appropriate visual check passed (Web breakpoints or JavaFX desktop resize + Scene Builder)
