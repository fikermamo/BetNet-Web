# DESIGN.md — Real Estate Marketplace Design System

**Project:** Bet Net — Real Estate Marketplace Management System  
**Repository:** `https://github.com/meron-s/Bet_Net.git`  
**Brand Mark:** [design/bet-net-logo.jpg](./bet-net-logo.jpg) (`Bet Net` / `BET NET`)  
**Applications Covered:**
1. **Thymeleaf Web Application** (Spring Boot + Spring MVC + Thymeleaf + HTML5 + CSS3 + JavaScript)
2. **JavaFX Desktop Administration Application** (JavaFX 25 + FXML + JavaFX CSS)

**Reference Sources:**
- [.agents/skills/ui-ux-pro-max/SKILL.md](../.agents/skills/ui-ux-pro-max/SKILL.md) (primary UI/UX design intelligence skill, applied within our approved palette and Thymeleaf / JavaFX stack)
- [docs/UI_UX_GUIDELINES.md](../docs/UI_UX_GUIDELINES.md) (canonical UI/UX specification)
- Visual design boards in [design/](./README.md)

---

## 1. Design Philosophy & Direction

### Design Philosophy
Build a trustworthy, high-clarity real estate marketplace where **architectural photography, verified property facts, and structured workflows** carry the experience—not decorative effects. Both the public/seller Thymeleaf web application and the internal JavaFX administration desktop application must share one coherent visual identity: quiet neutral/ivory workspaces, deep navy structural framing, restrained gold highlights for high-value actions, and disciplined blue interactive states.

### Direction
*(Visual and product direction for Bet Net across both client applications.)*

```text
Product:   Two-sided real estate marketplace (Thymeleaf web for buyers/sellers) and internal verification/operations console (JavaFX desktop for admins/staff), backed by one Spring Boot + MySQL core.
Character: Architectural, trustworthy, composed, precise.
World:     Limestone and warm architectural paper (#F7F6F2), deep maritime navy framing (#10233F / #09172B), brushed brass accents (#C99A45), natural daylight property photography.
Moments:   Full-bleed architectural property photography paired with crisp tabular pricing/specs; clean verification queues with side-by-side document review and single focal charts.
Signature: Configurable brand lockup in Manrope + hairline 1px #E9EDF2 borders + tabular-nums property prices/KPIs + restrained gold primary-tier actions.
```

> **Brand Name & Logo Rule:** The approved brand name is **Bet Net** (stylized `BET NET` in [design/bet-net-logo.jpg](./bet-net-logo.jpg)). Working placeholder names (`EstatePro`, `RealEstate Pro`, `HomeVista`) in the reference boards must **never** be used or hardcoded across templates or FXML. Still bind the brand name from Spring configuration / application properties (e.g., `${appBrandName}` defaulting to `Bet Net` in Thymeleaf and a central `AppConfig` / resource bundle in JavaFX) so it remains centrally managed.

---

## 2. Design Guardrails & UI UX Pro Max Integration

*(UI UX Pro Max provides design styles, layout compositions, UX/accessibility checks, chart selection, and `--stack javafx` recommendations. Project rules below always take precedence over generated defaults.)*

1. **Brand Palette Lock:** Preserve the approved Bet Net palette (`#10233F`, `#09172B`, `#2563EB`, `#C99A45`, `#E9C982`, `#F7F6F2`, `#FFFFFF`) defined in §3 via `tokens.css` (Web) and `admin-tokens.css` (JavaFX). Never replace it with an auto-generated UI UX Pro Max color palette without user approval, and never place raw hex codes, `rgb()`/`hsl()`/`oklch()`, or Tailwind classes inside Thymeleaf templates or `.fxml` files.
2. **Stack Translation Discipline:** Use UI UX Pro Max recommendations for layout hierarchy, spacing, component patterns, and JavaFX enterprise ergonomics (`--stack javafx`). Translate Web styling patterns strictly into semantic HTML5 + Thymeleaf + vanilla CSS3 + JavaScript; never introduce React, Next.js, or Tailwind CSS.
3. **Architectural Restraint:** Let property photography, crisp tabular pricing/metrics, and structured administrative tables carry the interface. Avoid heavy ambient blurs (`backdrop-blur`), neon/aurora glows, rainbow charts, and layout-property animations (`transition: all`). Only apply a dark neutral photo scrim `--color-scrim` behind white text over property/hero photos for legibility.
4. **Marketing Pills vs. Domain Status Badges:** Marketing hype pills (`NEW`, `POPULAR`, `MOST POPULAR`, `AI-POWERED`, `FEATURED`) are banned. Domain **Status Badges** (`Approved`, `Pending`, `Rejected`, `For Sale`, `Sold`, `Active`, `Suspended`, `Expired`, `Under Review`, payment & subscription statuses) are approved and required using the WCAG-verified tokens in §6.
5. **Authentic Content & Assets:** No emojis in UI chrome, no `lorem ipsum`, no placeholder names (`EstatePro`, `RealEstate Pro`, `HomeVista`, `John Doe`, `Acme`), and no fabricated marketing counts (`"10K+ Properties"`). Only show counts, prices, and currency returned by the Spring Boot backend.
6. **Composition Variety:** Tailor page layouts to real estate workflows—avoid repetitive generic SaaS templates or identical 3-column icon-box marketing rows. Reserve elevated cards for separable domain objects (listings, subscription plans, conversations, appointments, dashboard summary cards).

---

## 3. Color Tokens

### Approved Project Palette & Accessible Text Variants
All colors below are locked to the project's approved palette. Both CSS3 and JavaFX CSS must define and reference these tokens rather than repeating raw hex values in views or components. Original brand/semantic colors are preserved for icons, dots, borders, and indicators; darker accessible text variants (`>= 4.5:1` WCAG AA) are added where needed for small text legibility.

| Token Name | Hex | CSS3 Variable | JavaFX Looked-Up Color | Approved Usage |
| :--- | :--- | :--- | :--- | :--- |
| Primary Navy | `#10233F` | `--color-navy` | `-fx-color-navy` | Main brand, top nav, headings, primary buttons, text on gold |
| Deep Navy | `#09172B` | `--color-navy-deep` | `-fx-color-navy-deep` | Dark structural backgrounds, desktop/seller sidebars, footer |
| Royal Blue | `#2563EB` | `--color-blue` | `-fx-color-blue` | Links, active nav/filter states, focus indicators, selected controls |
| Warm Gold | `#C99A45` | `--color-gold` | `-fx-color-gold` | Selective premium actions (`<= 10%` of viewport), key brand highlight |
| Light Gold | `#E9C982` | `--color-gold-light` | `-fx-color-gold-light` | Subtle gold hover/border accent on dark navy surfaces |
| White | `#FFFFFF` | `--color-surface` | `-fx-color-surface` | Cards, forms, tables, elevated content panels |
| Warm Ivory | `#F7F6F2` | `--color-bg` | `-fx-color-bg` | Main page and workspace background |
| Light Gray | `#E9EDF2` | `--color-border` | `-fx-color-border` | Hairline 1px borders, table gridlines, dividers |
| Text Dark | `#172235` | `--color-text-primary` | `-fx-color-text-primary` | Primary body text, card titles, table cell text, text on gold |
| Text Muted | `#64748B` | `--color-text-muted` | `-fx-color-text-muted` | Secondary metadata on `#FFFFFF` (`4.76:1`), muted icons |
| Text Muted (On Ivory/Small) | `#475569` | `--color-text-muted-strong` | `-fx-color-text-muted-strong` | Accessible muted text on `#F7F6F2` (`7.01:1`) & `#FFFFFF` (`7.58:1`) |
| Success | `#15803D` | `--color-success` | `-fx-color-success` | Approved/active icons, borders, text on white (`5.02:1`) |
| Success Text / Surface | `#166534` / `#DCFCE7` | `--color-success-text` / `--color-badge-success-bg` | `-fx-color-success-text` / `-fx-color-badge-success-bg` | Accessible `Approved` / `Active` / `Paid` badge (`6.49:1`) |
| Warning | `#D97706` | `--color-warning` | `-fx-color-warning` | Pending/attention icons, dots, borders (`>= 3:1` UI contrast) |
| Warning Text / Surface | `#92400E` / `#FEF3C7` | `--color-warning-text` / `--color-badge-warning-bg` | `-fx-color-warning-text` / `-fx-color-badge-warning-bg` | Accessible warning text (`7.09:1` white / `6.56:1` ivory) & `Pending` badge (`6.37:1`) |
| Danger | `#DC2626` | `--color-danger` | `-fx-color-danger` | Rejected/destructive buttons, icons, text on white (`4.83:1`) |
| Danger Text / Surface | `#B91C1C` / `#FEE2E2` | `--color-danger-text` / `--color-badge-danger-bg` | `-fx-color-danger-text` / `-fx-color-badge-danger-bg` | Accessible `Rejected` / `Suspended` / `Failed` badge (`5.30:1`) |
| Info | `#0284C7` | `--color-info` | `-fx-color-info` | Informational icons, dots, borders |
| Info Text / Surface | `#0369A1` / `#E0F2FE` | `--color-info-text` / `--color-badge-info-bg` | `-fx-color-info-text` / `-fx-color-badge-info-bg` | Accessible info text (`5.93:1` white / `5.49:1` ivory) & `For Sale` / `Info` badge (`5.17:1`) |
| Under Review Text / Surface | `#1E40AF` / `#DBEAFE` | `--color-review-text` / `--color-badge-review-bg` | `-fx-color-review-text` / `-fx-color-badge-review-bg` | Accessible `Under Review` / `Scheduled` badge (`7.15:1`) |
| Neutral Badge Text / Surface | `#334155` / `#F1F5F9` | `--color-neutral-badge-text` / `--color-badge-neutral-bg` | `-fx-color-neutral-badge-text` / `-fx-color-badge-neutral-bg` | Accessible `Sold` / `Expired` / `Draft` / `Cancelled` badge (`9.45:1`) |

### Verified WCAG Contrast Pairing Rules (Mandatory)
Calculated against the exact hex values above:
- **Gold (`#C99A45`) Rule:** White (`#FFFFFF`) on Gold (`#C99A45`) is **`2.56:1` (FAILS WCAG AA)**, and Gold text on White is **`2.56:1` (FAILS)**. Therefore:
  - Gold-background buttons/highlights **MUST** use Dark Navy / Text Dark (`#10233F` = `6.14:1` or `#172235` = `6.22:1`) foreground text.
  - Gold (`#C99A45`) and Light Gold (`#E9C982`) text/icons may ONLY appear on Primary Navy (`#10233F`: `6.14:1`) or Deep Navy (`#09172B`: `7.01:1` / `11.24:1`).
- **Warning (`#D97706`) & Info (`#0284C7`) Rule:** `#D97706` (`3.19:1` on White) and `#0284C7` (`4.10:1` on White) are reserved for icons, indicator dots, and borders; use `--color-warning-text` (`#92400E`) and `--color-info-text` (`#0369A1`) for all warning/informational text on light surfaces and badges.
- **Muted Text (`#64748B`) Rule:** Passes `4.76:1` on White (`#FFFFFF`), and `4.40:1` on Warm Ivory (`#F7F6F2`). Use `--color-text-muted-strong` (`#475569`, `7.01:1`) for muted text placed directly over `#F7F6F2` Warm Ivory.
- **Gold Budget:** Keep `--color-gold` / `--color-blue` accent coverage restrained (`<= 10%` of the viewport). Neutral White (`#FFFFFF`) and Warm Ivory (`#F7F6F2`) must dominate content areas.

### Web Token Skeleton (`tokens.css`)
```css
:root {
  --color-navy: #10233F;
  --color-navy-deep: #09172B;
  --color-blue: #2563EB;
  --color-gold: #C99A45;
  --color-gold-light: #E9C982;
  --color-surface: #FFFFFF;
  --color-bg: #F7F6F2;
  --color-border: #E9EDF2;
  --color-text-primary: #172235;
  --color-text-muted: #64748B;
  --color-text-muted-strong: #475569;

  --color-success: #15803D;
  --color-success-text: #166534;
  --color-badge-success-bg: #DCFCE7;

  --color-warning: #D97706;
  --color-warning-text: #92400E;
  --color-badge-warning-bg: #FEF3C7;

  --color-danger: #DC2626;
  --color-danger-text: #B91C1C;
  --color-badge-danger-bg: #FEE2E2;

  --color-info: #0284C7;
  --color-info-text: #0369A1;
  --color-badge-info-bg: #E0F2FE;

  --color-review-text: #1E40AF;
  --color-badge-review-bg: #DBEAFE;

  --color-neutral-badge-text: #334155;
  --color-badge-neutral-bg: #F1F5F9;

  --color-scrim: rgba(9, 23, 43, 0.58);

  --font-heading: 'Manrope', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
  --font-body: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;

  --space-1: 4px;
  --space-2: 8px;
  --space-4: 16px;
  --space-6: 24px;
  --space-8: 32px;
  --space-12: 48px;
  --space-16: 64px;

  --radius-sm: 6px;
  --radius-md: 10px;
  --radius-lg: 14px;

  --shadow-sm: 0 1px 2px rgba(16, 35, 63, 0.06);
  --shadow-md: 0 6px 18px rgba(16, 35, 63, 0.08);

  --ease-standard: cubic-bezier(0.16, 1, 0.3, 1);
  --dur-fast: 150ms;
  --dur-medium: 220ms;
  --dur-entrance: 400ms;
}
```

### JavaFX Token Skeleton (`admin-tokens.css`)
```css
.root {
  -fx-color-navy: #10233F;
  -fx-color-navy-deep: #09172B;
  -fx-color-blue: #2563EB;
  -fx-color-gold: #C99A45;
  -fx-color-gold-light: #E9C982;
  -fx-color-surface: #FFFFFF;
  -fx-color-bg: #F7F6F2;
  -fx-color-border: #E9EDF2;
  -fx-color-text-primary: #172235;
  -fx-color-text-muted: #64748B;
  -fx-color-text-muted-strong: #475569;

  -fx-color-success: #15803D;
  -fx-color-success-text: #166534;
  -fx-color-badge-success-bg: #DCFCE7;

  -fx-color-warning: #D97706;
  -fx-color-warning-text: #92400E;
  -fx-color-badge-warning-bg: #FEF3C7;

  -fx-color-danger: #DC2626;
  -fx-color-danger-text: #B91C1C;
  -fx-color-badge-danger-bg: #FEE2E2;

  -fx-color-info: #0284C7;
  -fx-color-info-text: #0369A1;
  -fx-color-badge-info-bg: #E0F2FE;

  -fx-color-review-text: #1E40AF;
  -fx-color-badge-review-bg: #DBEAFE;

  -fx-color-neutral-badge-text: #334155;
  -fx-color-badge-neutral-bg: #F1F5F9;

  -fx-font-family: "Inter", "Segoe UI", sans-serif;
}
```

---

## 4. Typography

- **Font Families (Max 2):**
  - **Headings:** `Manrope` (bundled locally or linked safely with fallback `'Segoe UI', system-ui, sans-serif`).
  - **Body, Forms, Tables, Numbers & Analytics:** `Inter` (fallback `'Segoe UI', system-ui, sans-serif`).
- **Type Scale:**

| Element | Web Size (Desktop) | JavaFX Size | Line Height | Weight |
| :--- | :--- | :--- | :--- | :--- |
| Hero Heading | `52px–64px` (mobile `34px–40px`) | N/A | `1.06–1.12` | `600` (or `700` on hero only) |
| Page Heading | `32px–40px` | `24px–28px` | `1.15–1.2` | `600` |
| Section Heading | `24px–30px` | `18px–20px` | `1.25` | `600` |
| Card / Panel Heading | `18px–22px` | `15px–16px` | `1.3` | `600` |
| Body / Table Cell | `14px–16px` (`>= 16px` mobile inputs/prose) | `13px–14px` | `1.45–1.55` | `400–500` |
| Supporting / Meta | `12px–14px` | `12px` | `1.4` | `400` |
| Button | `14px–15px` | `13px–14px` | `1.0–1.2` | `500–600` |

- **Formatting Rules:**
  - Sentence case across headings, labels, navigation, and buttons (never all-caps `text-transform: uppercase`).
  - Zero negative letter-spacing under `16px`. Only display titles `>= 40px` may use subtle `-0.02em`.
  - Apply `font-variant-numeric: tabular-nums` on Web (and right-aligned monospaced-width figure columns in JavaFX) for all currency amounts, metrics, percentages, and dates.
  - Keep one consistent number/currency format per screen; currency symbol/code must come from backend configuration (never invent currency defaults).

---

## 5. Spacing, Radius & Elevation

### 8-Point Spacing Scale
Use consistent spacing steps derived from the 8px grid (`4px` allowed for tight inline icon/text gaps):
- `4px` — Minimal inline spacing (dot-to-label, icon-to-text nudge)
- `8px` — Compact spacing (form label to input, button gap, table cell vertical pad)
- `16px` — Standard spacing (card internal compact gap, toolbar item gap)
- `24px` — Component spacing (card padding `20–24px`, grid column gap, form group gap)
- `32px` — Section spacing (page edges `24–32px`, dashboard panel gap)
- `48px` — Large section spacing
- `64px` — Major web page vertical section separation

### Radius & Shadow Limits
- **Radius (max 3):** `--radius-sm: 6px` (buttons, inputs, small controls), `--radius-md: 10px` (cards, dropdowns, dialogs), `--radius-lg: 14px` (feature media/hero panels). Nested inner elements must never exceed `outerRadius - padding`.
- **Shadows (max 2):** `--shadow-sm` for resting elevated white cards over `#F7F6F2`, `--shadow-md` for hover/modals/menus. Prefer `1px solid #E9EDF2` hairlines over heavy drop shadows.

---

## 6. Reusable Component Standards

### Buttons
- **Primary:** Background `#10233F`, text `#FFFFFF`, border `none`, radius `6px`. Hover: subtle darken/shift (`#09172B`).
- **Secondary:** Background `#FFFFFF` or `transparent`, border `1px solid #10233F`, text `#10233F`.
- **Premium (Selective):** Background `#C99A45`, text `#10233F` (mandatory dark text for `6.14:1` contrast). Reserve for 1 high-value CTA per screen (e.g., Search CTA, Upgrade Plan, Add Property).
- **Danger:** Background `#DC2626` with `#FFFFFF` text (`4.83:1`) for confirmed destructive modals, or restrained `1px solid #DC2626` outline with `#DC2626` text for inline destructive triggers.
- **Required States:** Default, Hover, Focus-Visible (`2px solid #2563EB` offset `2px`), Active, Disabled (`opacity: 0.55`, non-interactive), and Loading (spinner + disabled click).
- **Rule:** Maximum **1** primary/premium focal CTA per section or toolbar.

### Cards
- White `#FFFFFF` surface, `1px solid #E9EDF2` border, `--shadow-sm`, `10px` radius, `20–24px` padding.
- **Strict Content Limit:** Cards are ONLY for separable objects (e.g., Property Listing card, Subscription Plan card, Saved Search / Appointment card). Property cards show: main photo (consistent 16:10 or 4:3 aspect ratio), title, location, backend-formatted price, concise specs (beds/baths/area), status indicator, and favorite toggle. No card-inside-card.

### Forms & Inputs
- Visible `<label for="...">` (Web) or `Label` with `labelFor` (JavaFX) above every field—never placeholder-only labels.
- Consistent control height (`42–44px` on Web for touch friendliness; `36–40px` in dense JavaFX forms).
- Border `#E9EDF2` (or `#CBD5E1` neutral control edge >= 3:1 when needed), focus border/ring `#2563EB`.
- Required field indicator (`*` explained once) + inline validation error (`#DC2626`, linked via `aria-describedby` on Web).

### Status Badges (Approved Domain Indicators)
Meaningful status badges are **approved** for marketplace listings, verifications, inspections, payments, and subscriptions. Always display readable status text alongside semantic color—never rely on color alone.
- **Approved / Active / Paid / Completed:** `--color-success-text` (`#166534`) on `--color-badge-success-bg` (`#DCFCE7`) — `6.49:1`
- **Pending / Grace Period / Awaiting Verification:** `--color-warning-text` (`#92400E`) on `--color-badge-warning-bg` (`#FEF3C7`) — `6.37:1`
- **Rejected / Suspended / Failed / Overdue:** `--color-danger-text` (`#B91C1C`) on `--color-badge-danger-bg` (`#FEE2E2`) — `5.30:1`
- **For Sale / Informational:** `--color-info-text` (`#0369A1`) on `--color-badge-info-bg` (`#E0F2FE`) — `5.17:1`
- **Under Review / Scheduled:** `--color-review-text` (`#1E40AF`) on `--color-badge-review-bg` (`#DBEAFE`) — `7.15:1`
- **Sold / Expired / Draft / Cancelled:** `--color-neutral-badge-text` (`#334155`) on `--color-badge-neutral-bg` (`#F1F5F9`) — `9.45:1`
- **Strict Ban Retained:** Never use marketing hype badges (`NEW`, `POPULAR`, `MOST POPULAR`, `FEATURED`, `AI-POWERED`) on cards or plans.

### Tables
- White `#FFFFFF` container, `1px solid #E9EDF2` row dividers, subtle header row, generous row padding (`12–16px` vertical).
- Toolbar directly above or integrated: Search input, Role/Status/Type filters, primary action if applicable.
- Right-align numeric/currency columns (`tabular-nums`).
- Must explicitly support: Loading state, Empty state (clear explanation + reset filter action), Error state (retry action), Pagination, and Row actions (with icon + accessible label/tooltip).

### Modals & Dialogs
- Use exclusively for: destructive action confirmations (delete, suspend, reject with reason), short focused forms, or record/document verification detail reviews.
- Scrim `--color-scrim`, `10px` radius, clear title, Escape/Cancel support, focus trapping on Web.

### Navigation
- **Public Web Topbar:** Configurable brand lockup (left), concise links (center/left), Search icon or Login/Register / User menu (right). Collapses cleanly to accessible mobile drawer `< 1024px`.
- **Seller Web Dashboard & JavaFX Admin Shell:** Persistent `#09172B` Deep Navy left sidebar (`240–260px`) with single-height rows (`36–40px` desktop, `>= 44px` mobile), `16–20px` monochrome icons in fixed-width icon column, active row highlight (`#10233F` / `#2563EB` accent indicator).

---

## 7. Web Design Standards (Thymeleaf + HTML5 + CSS3 + JS)

- **Architecture:** Shared layout template + reusable Thymeleaf fragments (`fragments/header.html`, `fragments/footer.html`, `fragments/property-card.html`, `fragments/sidebar.html`, `fragments/pagination.html`, `fragments/empty-state.html`).
- **Viewport & Layout:** `max-width: 1440px` centered container, horizontal padding `16px` (mobile) to `32px` (desktop). Use `min-height: 100dvh` (never `100vh`) for full-height app shells. Always set `min-width: 0` on flex/grid children to prevent overflow.
- **Responsive Breakpoints:** Verify every page at **`360px`**, **`768px`**, **`1024px`**, and **`1440px`** with **zero horizontal overflow**.
  - Mobile (`360px`): Single-column property cards, collapsible nav drawer, `>= 16px` input font size (prevents iOS zoom), `>= 44px` tap targets.
  - Tablet (`768px–1023px`): 2-column property grid, collapsible filter drawer.
  - Desktop (`>= 1024px`): 3-column property grid (listings) or filter sidebar + 2–3 column grid, full split hero.
- **Native Controls:** Standard HTML `<select>`, `<input type="date">`, checkboxes, and radios bound via Thymeleaf `th:field` are permitted and styled with tokens for reliable Spring MVC submission and built-in keyboard/screen-reader accessibility. Clickable elements must always be `<button>` or `<a href>`, never clickable `<div>`/`<span>`.
- **Homepage Consolidation:** Retain all core marketplace discovery capabilities in a balanced, non-repetitive layout:
  1. Main navigation + Hero with embedded property search bar (primary focal action).
  2. Open hairline trust & marketplace assurance strip (no 3-column icon-box cards).
  3. Featured verified properties grid + quick property category links.
  4. Consolidated "How the marketplace works" & "Why choose the platform" split showcase + Featured verified sellers/agents.
  5. Restrained Deep Navy call-to-action band + Footer.
- **Images & Visual Assets:** Preserve aspect ratio (`aspect-ratio: 16 / 10` or `4 / 3`, `object-fit: cover`), provide meaningful `alt` text (never filename or blank on content images), never reuse one stock photo across every property card, and apply a dark neutral `--color-scrim` gradient ONLY where text overlays photography. Real estate photography and design references will be supplied before implementing the relevant pages—never invent final brand marks or treat temporary placeholders as approved assets.

---

## 8. JavaFX Desktop Design Standards (JavaFX 25 + FXML + JavaFX CSS)

- **Target Environment:** Desktop-first (`1280x720` minimum, optimized for `1440x900` and `1920x1080`). Do **not** apply mobile web viewport rules (`360px` collapse, `100dvh`, Playwright/DOM scans) to JavaFX.
- **Shell Structure:** `BorderPane` root with:
  - Left: Deep Navy (`#09172B`) persistent navigation sidebar (`240px–260px`).
  - Top: Clean `#FFFFFF` toolbar (`56–64px` height) with page context title, active admin identity, notification indicator, and primary action.
  - Center: Warm Ivory (`#F7F6F2`) content area with `24–32px` padding and reusable FXML subviews loaded via controller navigation.
- **FXML & CSS Separation:**
  - Define layouts cleanly in `.fxml` files (compatible with Scene Builder `27.0.0`).
  - Style via shared `admin-tokens.css` and `admin-components.css` classes—zero inline color hexes in `.fxml` `style="..."` attributes.
  - Keep JavaFX controllers strictly limited to UI state, input validation feedback, and async calls to the backend REST client (`Platform.runLater` for UI thread updates). Zero SQL, zero duplicated business rules.
- **Tables & Review Workspaces:**
  - `TableView` uses constrained resize policies (`CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN` or explicit column widths), clear empty/loading placeholders (`setPlaceholder(...)`), and dedicated action columns.
  - Verification queues (Seller Verification, Property Verification) use split detail/preview panes so admins can inspect documents/images alongside Approve/Reject controls and review notes.
- **Charts:** Style JavaFX `LineChart`, `BarChart`, `PieChart` with muted `#E9EDF2` gridlines, `#64748B` tick labels, and Primary Navy (`#10233F`) / Royal Blue (`#2563EB`) / restrained semantic colors. Pair one focal chart with a compact table or ranked list rather than duplicating equal-sized charts.

---

## 9. Animation & Motion Principles

- **Web (CSS3):**
  - Animate `transform` and `opacity` **only**. Never use `transition: all` or animate `width`, `height`, `top`, `left`, `margin`, or `padding`.
  - Durations: `150ms` for hover/press/focus, `220ms` for menus/drawers/modals, `<= 400ms` for at most 1 subtle entrance per page.
  - Hover scaling must not exceed `1.02` (prefer subtle shadow/border/opacity shifts over scaling).
  - Always respect `@media (prefers-reduced-motion: reduce)` by disabling non-essential transitions.
- **JavaFX:**
  - Keep transitions minimal and functional (`FadeTransition` `<= 180ms` for view swaps/dialogs). Never use continuous pulsing loops or bouncy `ScaleTransition` hover effects.

---

## 10. Accessibility & Visual Quality Control

### Accessibility Baseline
- Keyboard-navigable (`Tab` / `Shift+Tab` / `Enter` / `Escape`) across all interactive controls in both Thymeleaf and JavaFX.
- Visible focus ring (`#2563EB`) on every interactive element (`:focus-visible` on Web; `:focused` in JavaFX CSS).
- Semantic landmarks (`<header>`, `<nav>`, `<main>`, `<footer>`, single `<h1>` per page) on Web; `labelFor` and descriptive `accessibleText` on icon-only controls in JavaFX.
- Confirmation dialogs before destructive or irreversible actions (delete listing, suspend user, reject verification).

### Pre-Finish Design Quality Review
Before marking any Web or JavaFX screen complete:
1. **UI UX Pro Max & Spec Check:** Review `.agents/skills/ui-ux-pro-max/SKILL.md` UX/accessibility criteria (and `--stack javafx` / `--domain ux` queries as needed), plus `design/DESIGN.md` brand tokens and `API_DESIGN.md` data contracts.
2. **Static Guardrail Scan:** Run `node scripts/design-scan.mjs` to verify zero raw hexes outside `tokens.css` / `admin-tokens.css`, zero Tailwind classes, zero banned placeholder names, zero `transition: all`, and valid spacing.
3. **Platform Verification:**
   - **Thymeleaf Web:** Inspect layout, focus rings, loading/empty/error/disabled states, and zero horizontal overflow at `360px`, `768px`, `1024px`, and `1440px` in a browser. *(Do not install Playwright/Chromium or external Node packages without user approval.)*
   - **JavaFX Admin:** Open `.fxml` in Scene Builder `27.0.0` to check hierarchy/constraints, confirm zero inline color hexes, and run `mvn javafx:run` at desktop sizes (`1280x720`, `1440x900`) to verify tables, resize behavior, dialogs, and focus order.
