# AGENTS.md — Real Estate Marketplace Management System

## Project Architecture & Technology Stack
- **Language & Build:** Java 25, Apache Maven
- **Brand & Repository:** **Bet Net** ([design/bet-net-logo.jpg](design/bet-net-logo.jpg)) | `https://github.com/meron-s/Bet_Net.git` (follow [TEAM_COLLABORATION_AND_GITHUB_WORKFLOW.md](TEAM_COLLABORATION_AND_GITHUB_WORKFLOW.md); never auto-commit, push, or switch branches without explicit user approval)
- **Web Application:** Java Spring Boot, Spring MVC, Thymeleaf, HTML5, CSS3, JavaScript
- **Desktop Admin Application:** JavaFX 25, FXML, JavaFX CSS (communicates exclusively via Spring Boot REST APIs; never accesses MySQL directly)
- **Database:** MySQL (via JDBC / Spring `JdbcTemplate` / Flyway)
- **Do NOT introduce** React, Next.js, Tailwind CSS, microservices, or unapproved dependencies/packages.

## Mandatory Pre-Task Reading
Before designing, building, or editing **any** UI page, fragment, stylesheet, or FXML view, read:
1. [.agents/skills/ui-ux-pro-max/SKILL.md](.agents/skills/ui-ux-pro-max/SKILL.md) (primary UI/UX design intelligence skill)
2. [design/DESIGN.md](design/DESIGN.md) (approved Bet Net color palette, typography, tokens, and Web/JavaFX component standards)
3. [docs/UI_UX_GUIDELINES.md](docs/UI_UX_GUIDELINES.md) (page specifications, UI UX Pro Max workflow adaptation, and review criteria)
4. Relevant visual reference boards under [design/](design/README.md)
5. [ARCHITECTURE.md](ARCHITECTURE.md), [API_DESIGN.md](API_DESIGN.md), and [SECURITY.md](SECURITY.md)

## UI Non-Negotiables (Always Active)
- **Use UI UX Pro Max Within Approved Stack & Brand:** Query `.agents/skills/ui-ux-pro-max/scripts/search.py` via `.\.venv\Scripts\python.exe` for layout patterns, styles, typography scale, chart selection, UX/accessibility checks, and `--stack javafx` guidance. Translate all Web styling suggestions into semantic HTML5 + Thymeleaf + vanilla CSS3 (`tokens.css`) and never adopt React, Next.js, or Tailwind CSS.
- **Approved Brand & Tokens Only:** Preserve the Bet Net project palette (`#10233F` Navy, `#09172B` Deep Navy, `#2563EB` Royal Blue, `#C99A45` Gold, `#E9C982` Light Gold, `#F7F6F2` Warm Ivory, `#FFFFFF` White) via CSS3 custom properties (`tokens.css`) or JavaFX looked-up colors (`admin-tokens.css`). Never replace this palette with an auto-generated palette without explicit user approval, and never embed raw hex colors or Tailwind classes inside Thymeleaf templates or `.fxml` files.
- **WCAG Pairing Lock:**
  - Gold (`#C99A45`) buttons/surfaces MUST use dark navy text (`#10233F` or `#172235`), NEVER white (`#FFFFFF`).
  - Gold (`#C99A45` / `#E9C982`) text/icons are allowed ONLY on `#10233F` or `#09172B` dark backgrounds.
  - Keep `#D97706` (Warning), `#0284C7` (Info), and `#64748B` (Muted) for icons/dots/borders (and `#64748B` on `#FFFFFF`); use the approved accessible text tokens from `design/DESIGN.md` (`#92400E` warning text, `#0369A1` info text, `#475569` muted-on-ivory, `#166534` success badge, `#B91C1C` danger badge) for small text and status badges.
- **Status Badges vs. Marketing Pills:**
  - Meaningful domain **Status Badges** (`Approved`, `Pending`, `Rejected`, `For Sale`, `Sold`, `Active`, `Suspended`, `Expired`, `Under Review`, payment & subscription statuses) are **approved** and required with WCAG-verified contrast and readable text.
  - Marketing hype pills (`NEW`, `POPULAR`, `MOST POPULAR`, `FEATURED`, `AI-POWERED`) remain prohibited.
- **Brand Name & Visual Assets:** Approved brand name is **Bet Net** ([design/bet-net-logo.jpg](design/bet-net-logo.jpg)); read it from central configuration rather than hardcoding literals or placeholder board names (`EstatePro`, `RealEstate Pro`, `HomeVista`). Never claim temporary placeholder property photos are approved assets, and never use `lorem ipsum`, fake stats, or emojis in UI chrome.
- **Homepage Consolidation:** Keep all core marketplace discovery features on the homepage by consolidating related sections into a balanced, varied real-estate layout rather than repetitive generic SaaS templates.
- **Typography & Spacing:** Use `Manrope` (headings) + `Inter` (body/numbers) with `tabular-nums` on prices/metrics, sentence case, and the 8-point spacing grid (`4/8/16/24/32/48/64px`).
- **Reusable Components & Separation of Concerns:**
  - Thymeleaf: use shared fragments (`header`, `footer`, `property-card`, `sidebar`, `pagination`, `empty-state`).
  - JavaFX: use shared `.fxml` components + JavaFX CSS classes; keep controllers strictly presentation-only.
- **Stop and Ask:** If a requirement conflicts with an approved design rule, contrast requirement, or architecture constraint, stop and ask the user rather than silently inventing colors or bypassing rules.

## Platform-Separated Verification Rules
- **Zero-Dependency Static Scan:** Run `node scripts/design-scan.mjs` before completing any UI change across HTML, CSS, JS, or FXML files.
- **Thymeleaf Web Views:** Audit HTML/CSS via `scripts/design-scan.mjs` and verify layout, focus rings, interactive states (loading/empty/error/disabled), and zero horizontal overflow at `360px`, `768px`, `1024px`, and `1440px` in a browser.
- **JavaFX Desktop Views:** Audit `.fxml` and JavaFX CSS via `scripts/design-scan.mjs` for zero inline hex styles, inspect layout structure in Scene Builder `27.0.0`, and verify runtime behavior (`mvn javafx:run`) at `1280x720` and `1440x900` (table resizing, modal confirmations, keyboard focus order). Never apply web-only tools (Playwright, `100dvh`, `360px` mobile rules) to JavaFX.
- **No Unapproved Tooling:** Do not install Playwright, Chromium, Node dev packages, or external design tools without explicit user permission.

## Development Workflow Tools (Graphify & Ponytail)
- **Graphify (Project-Local `.venv`):** Always-on rule in [.agents/rules/graphify.md](.agents/rules/graphify.md), skill in [.agents/skills/graphify/SKILL.md](.agents/skills/graphify/SKILL.md), and guide in [docs/DEVELOPER_TOOLS.md](docs/DEVELOPER_TOOLS.md). Before substantial changes or codebase/architecture questions, query `graphify-out/graph.json` first (`.\.venv\Scripts\graphify query|def|callers|path|explain`). After modifying code files, run `.\.venv\Scripts\graphify update .` to refresh AST nodes/edges. Remember to distinguish documentation-extracted concepts from implemented Java/Web code.
- **Ponytail (Workspace-Scoped):** Always-on rule in [.agents/rules/ponytail.md](.agents/rules/ponytail.md) and 7 official skills under [.agents/skills/](.agents/skills/) (`ponytail`, `ponytail-review`, `ponytail-audit`, `ponytail-debt`, `ponytail-gain`, `ponytail-help`, `ponytail-task-to-pr`). Keep implementations minimal, reuse existing components/services, and NEVER compromise validation, security, accessibility, error handling, or tests. Always keep [AGENTS.md](AGENTS.md), [ARCHITECTURE.md](ARCHITECTURE.md), [SECURITY.md](SECURITY.md), and [design/DESIGN.md](design/DESIGN.md) authoritative over brevity.
